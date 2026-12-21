/**
 * 에디터 평문으로 글자 수를 근사 계산한다.
 * 백엔드 TextCounter 기준: 공백 포함, 줄바꿈 제외, 유니코드 코드 포인트 단위.
 * 저장 후에는 서버가 계산한 wordCount로 교체한다.
 */
export function countChars(plainText: string): { withSpaces: number; withoutSpaces: number } {
  let withSpaces = 0;
  let withoutSpaces = 0;
  for (const ch of plainText) {
    if (ch === '\n' || ch === '\r') continue;
    withSpaces++;
    if (!/\s/u.test(ch)) withoutSpaces++;
  }
  return { withSpaces, withoutSpaces };
}
