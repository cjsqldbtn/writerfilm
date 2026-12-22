import { Pencil, Trash2 } from 'lucide-react';
import type { WorldSettingDetail, WorldSettingSummary } from '../../api/world';
import { btnDanger, btnGhost, card } from '../calendar/ui';
import RelationPanel from './RelationPanel';
import { categoryBadge } from './worldUi';

interface Props {
  setting: WorldSettingDetail;
  candidates: WorldSettingSummary[];
  onEdit: () => void;
  onDelete: () => void;
  onRelationsChanged: () => void;
  onOpen: (settingId: number) => void;
}

/** 세계관 설정 상세 (본문 + 연결 관계) */
export default function WorldSettingView({ setting, candidates, onEdit, onDelete, onRelationsChanged, onOpen }: Props) {
  return (
    <div className={`${card} space-y-5`}>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="min-w-0">
          <span className={`inline-block text-[11px] font-bold px-2 py-0.5 rounded ${categoryBadge(setting.category)}`}>{setting.category}</span>
          <h3 className="font-bold text-lg mt-1.5 break-words">{setting.title}</h3>
        </div>
        <div className="flex gap-2 shrink-0">
          <button onClick={onEdit} className={btnGhost}>
            <Pencil className="w-3.5 h-3.5" /> 수정
          </button>
          <button onClick={onDelete} className={btnDanger}>
            <Trash2 className="w-3.5 h-3.5" /> 삭제
          </button>
        </div>
      </div>
      {setting.content ? (
        <p className="text-sm leading-relaxed whitespace-pre-wrap break-words text-slate-700 dark:text-slate-200">{setting.content}</p>
      ) : (
        <p className="text-sm text-slate-400">본문이 없습니다.</p>
      )}
      <div className="pt-4 border-t border-slate-100 dark:border-slate-800">
        <RelationPanel
          settingId={setting.settingId}
          relations={setting.relations}
          candidates={candidates}
          onChanged={onRelationsChanged}
          onOpen={onOpen}
        />
      </div>
    </div>
  );
}
