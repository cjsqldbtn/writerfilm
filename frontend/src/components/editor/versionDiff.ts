/**
 * 버전 비교 (설계서 5.5: 문장·문단 단위 변경을 시각적으로 표시).
 * 문단 단위로 먼저 비교하고, 바뀐 문단끼리는 단어(공백 포함 토큰) 단위로 한 번 더 비교한다. 외부 라이브러리 없이 LCS로 계산한다.
 */

export type DiffOp<T> = { type: 'equal' | 'del' | 'add'; value: T };

/** 한 줄(문단) 비교 결과 */
export type ParagraphDiff =
  | { type: 'equal'; text: string }
  | { type: 'del'; text: string }
  | { type: 'add'; text: string }
  /** 같은 위치의 문단이 수정됨: 단어 단위 변경 */
  | { type: 'change'; parts: DiffOp<string>[] };

/** LCS 표 크기 상한 (넘으면 가운데 구간 전체를 삭제 후 추가로 본다) */
const MAX_CELLS = 4_000_000;

/** 두 시퀀스의 차이 (공통 접두·접미를 먼저 떼고 가운데만 LCS) */
export function diffSeq<T>(a: readonly T[], b: readonly T[]): DiffOp<T>[] {
  let start = 0;
  while (start < a.length && start < b.length && a[start] === b[start]) start++;
  let endA = a.length;
  let endB = b.length;
  while (endA > start && endB > start && a[endA - 1] === b[endB - 1]) {
    endA--;
    endB--;
  }
  const ops: DiffOp<T>[] = [];
  for (let i = 0; i < start; i++) ops.push({ type: 'equal', value: a[i] });

  const n = endA - start;
  const m = endB - start;
  if (n > 0 && m > 0 && (n + 1) * (m + 1) <= MAX_CELLS) {
    // dp[i][j] = a[start+i..endA) 와 b[start+j..endB) 의 LCS 길이
    const w = m + 1;
    const dp = new Uint32Array((n + 1) * w);
    for (let i = n - 1; i >= 0; i--) {
      for (let j = m - 1; j >= 0; j--) {
        dp[i * w + j] =
          a[start + i] === b[start + j] ? dp[(i + 1) * w + j + 1] + 1 : Math.max(dp[(i + 1) * w + j], dp[i * w + j + 1]);
      }
    }
    let i = 0;
    let j = 0;
    while (i < n && j < m) {
      if (a[start + i] === b[start + j]) {
        ops.push({ type: 'equal', value: a[start + i] });
        i++;
        j++;
      } else if (dp[(i + 1) * w + j] >= dp[i * w + j + 1]) {
        ops.push({ type: 'del', value: a[start + i++] });
      } else {
        ops.push({ type: 'add', value: b[start + j++] });
      }
    }
    while (i < n) ops.push({ type: 'del', value: a[start + i++] });
    while (j < m) ops.push({ type: 'add', value: b[start + j++] });
  } else {
    for (let i = start; i < endA; i++) ops.push({ type: 'del', value: a[i] });
    for (let j = start; j < endB; j++) ops.push({ type: 'add', value: b[j] });
  }
  for (let i = endA; i < a.length; i++) ops.push({ type: 'equal', value: a[i] });
  return ops;
}

const BLOCK_TAGS = new Set(['P', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 'PRE', 'LI', 'UL', 'OL', 'BLOCKQUOTE', 'DIV', 'HR']);

/** 에디터 HTML을 문단 텍스트 배열로 바꾼다 (빈 문단 제외). DOMParser는 스크립트를 실행하지 않는다. */
export function htmlToParagraphs(html: string): string[] {
  if (!html) return [];
  const doc = new DOMParser().parseFromString(html, 'text/html');
  const out: string[] = [];
  const walk = (el: Element) => {
    for (const child of Array.from(el.children)) {
      if (child.tagName === 'HR') {
        out.push('* * *');
      } else if (Array.from(child.children).some((c) => BLOCK_TAGS.has(c.tagName))) {
        walk(child); // 목록, 인용 등 블록을 품은 요소
      } else {
        const text = (child.textContent ?? '').replace(/\u00a0/g, ' ');
        if (text.trim()) out.push(text);
      }
    }
  };
  walk(doc.body);
  return out;
}

/** 공백을 보존하는 단어 토큰 */
function tokenize(text: string): string[] {
  return text.split(/(\s+)/).filter((t) => t.length > 0);
}

/** 이전 본문(oldHtml)에서 새 본문(newHtml)으로의 변경 */
export function diffHtml(oldHtml: string, newHtml: string): ParagraphDiff[] {
  const ops = diffSeq(htmlToParagraphs(oldHtml), htmlToParagraphs(newHtml));
  const result: ParagraphDiff[] = [];
  let k = 0;
  while (k < ops.length) {
    if (ops[k].type === 'equal') {
      result.push({ type: 'equal', text: ops[k].value });
      k++;
      continue;
    }
    // 연속된 삭제·추가 묶음: 앞에서부터 짝지어 단어 단위로 비교하고 남는 것은 문단 삭제/추가로 표시
    const dels: string[] = [];
    const adds: string[] = [];
    while (k < ops.length && ops[k].type !== 'equal') {
      (ops[k].type === 'del' ? dels : adds).push(ops[k].value);
      k++;
    }
    const pairs = Math.min(dels.length, adds.length);
    for (let p = 0; p < pairs; p++) {
      result.push({ type: 'change', parts: mergeParts(diffSeq(tokenize(dels[p]), tokenize(adds[p]))) });
    }
    for (let p = pairs; p < dels.length; p++) result.push({ type: 'del', text: dels[p] });
    for (let p = pairs; p < adds.length; p++) result.push({ type: 'add', text: adds[p] });
  }
  return result;
}

/** 같은 유형의 연속 토큰을 합친다 */
function mergeParts(ops: DiffOp<string>[]): DiffOp<string>[] {
  const merged: DiffOp<string>[] = [];
  for (const op of ops) {
    const last = merged[merged.length - 1];
    if (last && last.type === op.type) last.value += op.value;
    else merged.push({ ...op });
  }
  return merged;
}

/** 변경 요약 (문단 수) */
export function summarize(diff: ParagraphDiff[]): { added: number; deleted: number; changed: number } {
  let added = 0;
  let deleted = 0;
  let changed = 0;
  for (const d of diff) {
    if (d.type === 'add') added++;
    else if (d.type === 'del') deleted++;
    else if (d.type === 'change') changed++;
  }
  return { added, deleted, changed };
}
