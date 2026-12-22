const BADGES = [
  'bg-purple-100 dark:bg-purple-950 text-purple-600 dark:text-purple-400',
  'bg-amber-100 dark:bg-amber-950 text-amber-600 dark:text-amber-400',
  'bg-emerald-100 dark:bg-emerald-950 text-emerald-600 dark:text-emerald-400',
  'bg-sky-100 dark:bg-sky-950 text-sky-600 dark:text-sky-400',
  'bg-rose-100 dark:bg-rose-950 text-rose-600 dark:text-rose-400',
  'bg-indigo-100 dark:bg-indigo-950 text-indigo-600 dark:text-indigo-400',
  'bg-teal-100 dark:bg-teal-950 text-teal-600 dark:text-teal-400',
  'bg-orange-100 dark:bg-orange-950 text-orange-600 dark:text-orange-400',
];

/** 카테고리 이름별로 일정한 배지 색 */
export function categoryBadge(category: string): string {
  let h = 0;
  for (const ch of category) h = (h * 31 + ch.codePointAt(0)!) >>> 0;
  return BADGES[h % BADGES.length];
}
