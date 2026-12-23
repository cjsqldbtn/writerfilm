import axios from 'axios';
import { chapterApi, type ChapterConflict, type ChapterSaveResult } from '../../api/chapters';
import { errorMessage, errorStatus } from '../../api/client';
import { draftStorage } from './draftStorage';

/**
 * 저장 상태
 * - saved: 서버와 동기화됨
 * - dirty: 변경 사항 있음 (Debounce 대기)
 * - saving: 저장 요청 진행 중
 * - offline: 네트워크 실패, 로컬 임시 저장 후 재시도 대기
 * - error: 서버가 저장을 거절함 (로컬 임시 저장됨)
 * - conflict: 409, 사용자가 해결할 때까지 자동 저장 중지
 */
export type SaveStatus = 'saved' | 'dirty' | 'saving' | 'offline' | 'error' | 'conflict';

export interface SessionListener {
  status(status: SaveStatus, message: string | null): void;
  /** upToDate: 저장한 내용이 현재 에디터 내용과 같음 (서버 글자 수를 그대로 표시해도 됨) */
  saved(result: ChapterSaveResult, upToDate: boolean): void;
  conflict(conflict: ChapterConflict): void;
}

/** 자동 저장 대기 시간 기본값 (환경 설정 > 자동 저장 설정의 기본값과 같음) */
export const DEFAULT_DEBOUNCE_MS = 1500;
/** 설정 값이 비정상이어도 이 범위 안에서만 쓴다 (서버 검증 범위와 같음) */
const MIN_DEBOUNCE_MS = 500;
const MAX_DEBOUNCE_MS = 10000;
const RETRY_BASE_MS = 2000;
const RETRY_MAX_MS = 60000;
/** 화면을 떠난 뒤(분리된 세션)에는 재시도 횟수를 제한한다. 원고는 로컬 임시 저장에 남는다. */
const DETACHED_MAX_RETRY = 5;

/** 분리된 세션의 저장 요청을 기다리는 최대 시간. 넘으면 기다리지 않고 세션을 멈춘다. */
const SETTLE_TIMEOUT_MS = 10000;

const noop = () => undefined;

/**
 * 회차별 최신 세션. 같은 회차에 세션이 둘 이상 살아 있으면 서로 다른 기준 토큰으로 저장해
 * 자기 저장에 409가 나거나, 오래된 내용이 임시 저장을 덮어쓴다. 새 세션이 만들어지면 이전 세션을 멈춘다.
 */
const registry = new Map<number, AutosaveSession>();

/**
 * 회차를 다시 열기 전에 호출한다. 그 회차의 분리된 세션이 저장 요청 중이면 끝날 때까지(최대 10초) 기다린 뒤,
 * 아직 저장하지 못한 최신 내용을 임시 저장에 남기고 세션을 멈춘다. 이후 서버 조회 결과와 임시 저장은
 * 이전 세션의 마지막 저장을 반영한다.
 */
export async function settleChapter(chapterId: number): Promise<void> {
  const prev = registry.get(chapterId);
  if (!prev || !prev.isDetached()) return;
  await prev.whenIdle(SETTLE_TIMEOUT_MS);
  if (registry.get(chapterId) !== prev) return; // 기다리는 동안 새 세션이 이어받음
  prev.handOff();
}

/**
 * 한 회차의 자동 저장 세션 (설계서 5.2).
 * - 입력이 멈추고 대기 시간(기본 1.5초, 환경 설정에서 0.5~10초) 뒤 저장, 동시에 한 요청만 보내고 그동안의 변경은 최신 내용 하나로 묶는다.
 * - baseUpdatedAt은 서버에서 받은 문자열을 그대로 보낸다.
 * - 409면 자동 저장을 멈추고 충돌을 알린다. 네트워크 오류면 로컬에 임시 저장하고 지수 백오프로 재시도한다.
 * 회차를 바꾸면 detach()로 남은 변경을 보낸 뒤 화면과 분리된다.
 */
export class AutosaveSession {
  private base: string;
  /** 서버에 저장된 것으로 확인된 마지막 내용 (같은 내용 재전송 방지) */
  private lastSaved: string;
  /** 마지막 캡처 이후 에디터가 바뀌었는지 */
  private dirty = false;
  /** 캡처했지만 아직 보내지 않은 최신 내용 */
  private pending: string | null = null;
  private inFlight = false;
  /** 충돌(409) 또는 폐기로 자동 저장 중지 */
  private blocked = false;
  private discarded = false;
  private failure: { kind: 'offline' | 'error'; message: string } | null = null;
  private debounceTimer: number | undefined;
  private retryTimer: number | undefined;
  private retryAttempt = 0;
  private detached = false;
  /** 같은 회차의 새 세션에 넘겨져 멈춤: 더 이상 요청·재시도·임시 저장을 하지 않는다 */
  private stopped = false;
  private idleWaiters: (() => void)[] = [];
  private readonly chapterId: number;
  private readonly getContent: () => string;
  private listener: SessionListener;
  /** 입력이 멈춘 뒤 저장까지 대기 시간(ms). 입력마다 다시 읽으므로 설정을 바꾸면 다음 입력부터 적용된다 */
  private readonly getDelay: () => number;

  constructor(
    chapterId: number,
    baseUpdatedAt: string,
    lastSavedContent: string,
    getContent: () => string,
    listener: SessionListener,
    getDelay: () => number = () => DEFAULT_DEBOUNCE_MS,
  ) {
    this.chapterId = chapterId;
    this.base = baseUpdatedAt;
    this.lastSaved = lastSavedContent;
    this.getContent = getContent;
    this.listener = listener;
    this.getDelay = getDelay;
    const prev = registry.get(chapterId);
    // 새 세션은 열 때 서버 본문 또는 임시 저장을 이미 읽었으므로 이전 세션은 임시 저장을 건드리지 않고 멈춘다
    if (prev && prev !== this) prev.stop();
    registry.set(chapterId, this);
  }

  isDetached(): boolean {
    return this.detached;
  }

  /** 진행 중인 저장 요청이 끝날 때까지 기다린다 (최대 timeoutMs) */
  whenIdle(timeoutMs: number): Promise<void> {
    if (!this.inFlight) return Promise.resolve();
    return new Promise((resolve) => {
      const timer = window.setTimeout(done, timeoutMs);
      function done() {
        window.clearTimeout(timer);
        resolve();
      }
      this.idleWaiters.push(done);
    });
  }

  /**
   * 멈춘 이전 세션의 늦은 저장 성공을 이어받는다. 이 세션이 같은 기준 토큰에서 시작했다면 서버는 이제 content를
   * newBase로 갖고 있으므로 기준을 옮긴다 (그대로 두면 다음 저장이 자기 저장 때문에 409가 된다).
   */
  adoptSave(sentBase: string, newBase: string, content: string): void {
    if (this.stopped || this.discarded || this.base !== sentBase) return;
    this.base = newBase;
    this.lastSaved = content;
  }

  /** 분리된 세션을 다음 세션에 넘긴다: 저장하지 못한 내용을 임시 저장에 남기고 멈춘다 */
  handOff(): void {
    if (this.stopped) return;
    if (this.hasUnsaved()) draftStorage.save(this.chapterId, this.latestLocal(), this.base);
    this.stop();
  }

  /** 모든 타이머를 멈추고 이후 요청·임시 저장을 하지 않는다 (진행 중인 요청의 결과는 무시) */
  stop(): void {
    this.stopped = true;
    this.blocked = true;
    window.clearTimeout(this.debounceTimer);
    window.clearTimeout(this.retryTimer);
    this.debounceTimer = undefined;
    this.retryTimer = undefined;
    this.listener = { status: noop, conflict: noop, saved: this.listener.saved };
    if (registry.get(this.chapterId) === this) registry.delete(this.chapterId);
  }

  /** 에디터 내용이 바뀌었을 때 호출 (키 입력마다 호출해도 요청은 Debounce 후 한 번) */
  change(): void {
    if (this.discarded) return;
    this.dirty = true;
    if (this.blocked) return; // 충돌 해결 전까지 저장하지 않음 (내용은 덮어쓰기 때 사용)
    window.clearTimeout(this.debounceTimer);
    this.debounceTimer = window.setTimeout(() => {
      this.debounceTimer = undefined;
      this.capture();
      // 재시도 대기 중이면 최신 내용을 임시 저장에 반영
      if (this.failure && this.pending !== null) draftStorage.save(this.chapterId, this.pending, this.base);
      this.kick();
    }, this.debounceDelay());
    this.refresh();
  }

  /** 즉시 저장 (Ctrl+S, 회차 전환, 화면 이탈). 재시도 대기 중이어도 바로 보낸다. */
  flush(): void {
    if (this.blocked) return;
    window.clearTimeout(this.debounceTimer);
    this.debounceTimer = undefined;
    this.capture();
    if (this.retryTimer !== undefined) {
      window.clearTimeout(this.retryTimer);
      this.retryTimer = undefined;
    }
    this.kick();
  }

  /** 'online' 이벤트 등: 재시도 대기 중이면 바로 재시도 */
  retryNow(): void {
    if (this.retryTimer === undefined) return;
    this.flush();
  }

  /**
   * 버전 작업(수동 버전, 복원) 전에 호출한다. 남은 변경을 즉시 저장하고 저장 요청이 모두 끝날 때까지(최대 timeoutMs) 기다린 뒤,
   * 서버 본문이 지금 에디터 내용과 같으면 그 수정 토큰을 돌려준다. 충돌·저장 실패·시간 초과면 error를 돌려준다.
   */
  async syncNow(timeoutMs = SETTLE_TIMEOUT_MS): Promise<{ base: string } | { error: string }> {
    const deadline = Date.now() + timeoutMs;
    for (;;) {
      if (this.discarded || this.stopped) return { error: '이 화면의 자동 저장이 종료되었습니다. 회차를 다시 열어 주세요.' };
      if (this.blocked) return { error: '저장 충돌을 먼저 해결해 주세요.' };
      if (!this.inFlight && !this.dirty && this.pending === null) {
        if (this.failure) return { error: this.failure.message };
        return { base: this.base };
      }
      if (!this.inFlight) {
        this.flush();
        // flush 직후 같은 내용이라 보내지 않았거나 실패가 남아 있으면 위에서 판정한다
        if (!this.inFlight) {
          if (this.failure) return { error: this.failure.message };
          continue;
        }
      }
      const remaining = deadline - Date.now();
      if (remaining <= 0) return { error: '저장이 끝나지 않았습니다. 잠시 후 다시 시도해 주세요.' };
      await this.whenIdle(remaining);
      // 방금 보낸 요청이 실패했으면 곧바로 다시 보내지 않는다 (재시도는 세션의 백오프에 맡김)
      if (this.failure && !this.inFlight) return { error: this.failure.message };
    }
  }

  /** 충돌 해결 (b): 서버의 현재 토큰을 기준으로 내 내용을 덮어쓴다 */
  resolveOverwrite(currentUpdatedAt: string): void {
    if (this.discarded) return;
    this.base = currentUpdatedAt;
    this.blocked = false;
    this.failure = null;
    this.retryAttempt = 0;
    this.lastSaved = '\u0000'; // 내용이 이전 저장본과 같아도 반드시 전송
    this.dirty = true;
    this.flush();
    this.refresh();
  }

  /** 충돌 해결 (a) 등: 로컬 변경을 버리고 세션을 끝낸다 */
  discard(): void {
    this.discarded = true;
    this.blocked = true;
    this.dirty = false;
    this.pending = null;
    window.clearTimeout(this.debounceTimer);
    window.clearTimeout(this.retryTimer);
    this.debounceTimer = undefined;
    this.retryTimer = undefined;
    if (!this.stopped) draftStorage.remove(this.chapterId);
  }

  /** 저장되지 않은 변경이 있는지 */
  hasUnsaved(): boolean {
    if (this.discarded) return false;
    return this.dirty || this.pending !== null || this.inFlight || this.blocked;
  }

  /** 페이지를 닫기 직전: 동기적으로 로컬 임시 저장 (요청 완료를 기다릴 수 없으므로) */
  emergencyDraft(): void {
    if (this.stopped || !this.hasUnsaved()) return;
    draftStorage.save(this.chapterId, this.latestLocal(), this.base);
  }

  /** 화면과 분리: 남은 변경을 보내고 이후 상태 알림은 무시한다 (저장 결과 알림만 유지) */
  detach(): void {
    if (this.detached || this.stopped) return;
    if (this.blocked && !this.discarded) {
      // 충돌 상태로 떠나면 로컬 내용을 임시 저장해 다음에 열 때 복원할 수 있게 한다
      draftStorage.save(this.chapterId, this.latestLocal(), this.base);
    }
    this.flush();
    this.detached = true;
    this.listener = { status: noop, conflict: noop, saved: this.listener.saved };
  }

  /** 설정 값을 매번 읽어 범위 안으로 맞춘다 (이미 걸린 타이머·진행 중인 저장에는 영향 없음) */
  private debounceDelay(): number {
    const v = Number(this.getDelay());
    if (!Number.isFinite(v)) return DEFAULT_DEBOUNCE_MS;
    return Math.min(MAX_DEBOUNCE_MS, Math.max(MIN_DEBOUNCE_MS, v));
  }

  private latestLocal(): string {
    if (this.dirty) return this.getContent();
    return this.pending ?? this.getContent();
  }

  private capture(): void {
    if (!this.dirty) return;
    this.dirty = false;
    this.pending = this.getContent();
  }

  private kick(): void {
    if (this.stopped) return;
    if (this.inFlight || this.blocked || this.pending === null || this.retryTimer !== undefined) {
      this.refresh();
      return;
    }
    if (this.pending === this.lastSaved) {
      this.pending = null;
      this.failure = null;
      draftStorage.remove(this.chapterId);
      this.refresh();
      return;
    }
    void this.send(this.pending);
  }

  private async send(content: string): Promise<void> {
    this.pending = null;
    this.inFlight = true;
    this.refresh();
    let succeeded = false;
    const sentBase = this.base;
    try {
      const result = await chapterApi.saveContent(this.chapterId, content, sentBase);
      succeeded = true;
      if (this.stopped) registry.get(this.chapterId)?.adoptSave(sentBase, result.updatedAt, content);
      this.base = result.updatedAt;
      this.lastSaved = content;
      this.failure = null;
      this.retryAttempt = 0;
      const upToDate = !this.dirty && this.pending === null;
      if (this.stopped) {
        // 새 세션이 이 회차를 이어받았으므로 임시 저장은 새 세션 몫이다
      } else if (upToDate) {
        draftStorage.remove(this.chapterId);
      } else if (draftStorage.get(this.chapterId)) {
        // 남아 있는 임시 저장의 기준 토큰을 최신으로 맞춘다
        draftStorage.save(this.chapterId, this.latestLocal(), this.base);
      }
      this.listener.saved(result, upToDate);
    } catch (err) {
      if (this.discarded || this.stopped) return;
      if (this.pending === null) this.pending = content; // 더 새 내용이 없으면 실패한 내용을 다시 보낼 대상으로
      const status = errorStatus(err);
      if (status === 409) {
        const body = axios.isAxiosError<ChapterConflict>(err) ? err.response?.data : undefined;
        this.blocked = true;
        window.clearTimeout(this.debounceTimer);
        this.debounceTimer = undefined;
        draftStorage.save(this.chapterId, this.latestLocal(), this.base);
        if (body && typeof body.currentUpdatedAt === 'string') {
          this.listener.conflict(body);
        } else {
          this.failure = { kind: 'error', message: errorMessage(err, '다른 곳에서 먼저 수정되었습니다.') };
        }
      } else {
        draftStorage.save(this.chapterId, this.latestLocal(), this.base);
        const network = status === undefined;
        this.failure = network
          ? { kind: 'offline', message: '서버에 연결할 수 없어 이 기기에 임시 저장했습니다.' }
          : { kind: 'error', message: errorMessage(err, '저장하지 못했습니다.') };
        // 네트워크 오류·서버 오류는 자동 재시도, 4xx(검증 실패·권한·삭제됨)는 다음 입력이나 Ctrl+S 때 재시도
        if (network || (status !== undefined && status >= 500)) this.scheduleRetry();
      }
    } finally {
      this.inFlight = false;
      if (succeeded) this.kick();
      else this.refresh();
      if (!this.inFlight) {
        const waiters = this.idleWaiters;
        this.idleWaiters = [];
        waiters.forEach((w) => w());
      }
    }
  }

  private scheduleRetry(): void {
    if (this.retryTimer !== undefined) return;
    if (this.detached && this.retryAttempt >= DETACHED_MAX_RETRY) return;
    const delay = Math.min(RETRY_BASE_MS * 2 ** this.retryAttempt, RETRY_MAX_MS);
    this.retryAttempt++;
    this.retryTimer = window.setTimeout(() => {
      this.retryTimer = undefined;
      this.capture();
      this.kick();
    }, delay);
  }

  private refresh(): void {
    let status: SaveStatus;
    if (this.blocked) status = 'conflict';
    else if (this.inFlight) status = 'saving';
    else if (this.failure) status = this.failure.kind;
    else if (this.dirty || this.pending !== null) status = 'dirty';
    else status = 'saved';
    this.listener.status(status, this.failure?.message ?? null);
  }
}
