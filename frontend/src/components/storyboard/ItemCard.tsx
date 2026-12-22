import { useNavigate } from 'react-router-dom';
import { AlertTriangle, ChevronDown, ChevronUp, Link2, Pencil, Trash2 } from 'lucide-react';
import { ITEM_STATUS_LABEL, ITEM_TYPE_LABEL, LINK_ROLE_LABEL, type StoryboardItem } from '../../api/storyboard';
import { ITEM_STATUS_TEXT, ITEM_TYPE_BADGE, iconBtn } from './storyboardUi';

interface Props {
  item: StoryboardItem;
  busy: boolean;
  /** 필터 중에는 순서 이동을 막는다 (보이지 않는 항목과 섞이지 않도록) */
  canMoveUp: boolean;
  canMoveDown: boolean;
  onToggleCheck: () => void;
  onMoveUp: () => void;
  onMoveDown: () => void;
  onEdit: () => void;
  onDelete: () => void;
  onLink: () => void;
}

/** 스토리 항목 카드. '확인 필요'면 붉은 배경·테두리·경고 아이콘으로 강조 (설계서 5.6) */
export default function ItemCard({
  item,
  busy,
  canMoveUp,
  canMoveDown,
  onToggleCheck,
  onMoveUp,
  onMoveDown,
  onEdit,
  onDelete,
  onLink,
}: Props) {
  const navigate = useNavigate();
  const card = item.needsCheck
    ? 'bg-red-50/90 dark:bg-red-950/40 border-red-400 dark:border-red-700 ring-1 ring-red-400/30'
    : 'bg-slate-50/70 dark:bg-slate-850 border-slate-200/80 dark:border-slate-800';

  return (
    <div className={`group p-3.5 rounded-xl border transition-all ${card}`}>
      <div className="flex items-center justify-between gap-2 mb-1.5">
        <div className="flex items-center gap-1.5 min-w-0">
          <span className={`text-[10px] font-bold px-2 py-0.5 rounded ${ITEM_TYPE_BADGE[item.itemType] ?? ITEM_TYPE_BADGE.ETC}`}>
            {ITEM_TYPE_LABEL[item.itemType] ?? item.itemType}
          </span>
          <span className={`text-[11px] ${ITEM_STATUS_TEXT[item.status] ?? 'text-slate-400'}`}>
            {ITEM_STATUS_LABEL[item.status] ?? item.status}
          </span>
        </div>
        <label
          className={`inline-flex items-center gap-1 text-[11px] font-bold cursor-pointer select-none shrink-0 ${
            item.needsCheck ? 'text-red-600 dark:text-red-400' : 'text-slate-400'
          }`}
        >
          <input
            type="checkbox"
            checked={item.needsCheck}
            disabled={busy}
            onChange={onToggleCheck}
            className="rounded accent-red-600 cursor-pointer"
          />
          <span>확인 필요</span>
        </label>
      </div>

      <h5
        className={`font-bold text-sm leading-snug break-words flex items-start gap-1 ${
          item.needsCheck ? 'text-red-700 dark:text-red-300' : ''
        }`}
      >
        {item.needsCheck && <AlertTriangle className="w-3.5 h-3.5 mt-0.5 shrink-0" />}
        <span>{item.title}</span>
      </h5>
      {item.content && (
        <p className="text-xs text-slate-500 dark:text-slate-400 mt-1 leading-relaxed whitespace-pre-wrap break-words line-clamp-4">
          {item.content}
        </p>
      )}

      <div className="mt-3 pt-2 border-t border-black/5 dark:border-white/5 flex items-center gap-1.5 flex-wrap">
        <button
          onClick={onLink}
          disabled={busy}
          title="원고 회차 연결"
          className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded-md text-[11px] font-semibold text-indigo-600 dark:text-indigo-400 hover:bg-indigo-50 dark:hover:bg-indigo-950"
        >
          <Link2 className="w-3 h-3" /> 연결
        </button>
        {item.links.length === 0 ? (
          <span className="text-[11px] text-slate-400">연결된 회차 없음</span>
        ) : (
          item.links.map((l) => (
            <button
              key={l.chapterId}
              onClick={() => navigate(`/editor/${l.chapterId}`)}
              title={`${l.chapterNo}화 ${l.chapterTitle} · ${LINK_ROLE_LABEL[l.linkRole] ?? l.linkRole} — 에디터로 이동`}
              className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-indigo-600 hover:bg-indigo-700 text-white text-[11px] font-semibold transition-colors"
            >
              <span>{l.chapterNo}화</span>
              <span className="opacity-75 font-normal">{LINK_ROLE_LABEL[l.linkRole] ?? l.linkRole}</span>
            </button>
          ))
        )}
        <div className="ml-auto flex items-center">
          <button onClick={onMoveUp} disabled={busy || !canMoveUp} className={iconBtn} title="위로" aria-label="위로">
            <ChevronUp className="w-3.5 h-3.5" />
          </button>
          <button onClick={onMoveDown} disabled={busy || !canMoveDown} className={iconBtn} title="아래로" aria-label="아래로">
            <ChevronDown className="w-3.5 h-3.5" />
          </button>
          <button onClick={onEdit} disabled={busy} className={iconBtn} title="수정" aria-label="수정">
            <Pencil className="w-3.5 h-3.5" />
          </button>
          <button
            onClick={onDelete}
            disabled={busy}
            className={`${iconBtn} hover:text-red-600!`}
            title="삭제"
            aria-label="삭제"
          >
            <Trash2 className="w-3.5 h-3.5" />
          </button>
        </div>
      </div>
    </div>
  );
}
