# 협업 규칙

모든 작업은 [Jira MAD](https://madeby.atlassian.net/jira/software/projects/MAD/summary) 티켓에서 시작합니다.

## 작업 순서

1. Jira 티켓을 만들고 번호를 확인합니다.
2. `develop`에서 작업 브랜치를 만듭니다.
3. `develop`으로 PR을 올립니다.
4. 본인을 제외한 팀원 1명이 승인하면 머지합니다.
5. 주간 개발이 끝나면 `develop`에서 `main`으로 PR을 올리고, 멘토님이 승인하면 머지합니다.

`main`과 `develop`에는 직접 push하지 않습니다.

## 브랜치 이름

`type/도메인-티켓번호-설명`

- `feat/정산-MAD-1-user-로그인`
- `fix/경매-MAD-23-입찰-오류`

Git 브랜치 이름에는 `[`를 쓸 수 없어 도메인에 대괄호를 붙이지 않습니다.
티켓 번호는 Jira에 나온 그대로 씁니다. (`MAD-01`이 아니라 `MAD-1`)

## 커밋 메시지

`티켓번호 type: 요약`

- `MAD-1 feat: 홈 화면 UI 구현`
- `MAD-23 fix: 토스트 미표시 버그 수정`

type은 소문자로 쓰고 scope는 쓰지 않습니다.

| type | 용도 |
| --- | --- |
| feat | 새로운 기능 추가 |
| fix | 버그 수정 |
| docs | 문서 수정 |
| style | 코드 포맷 수정 |
| refactor | 기능 변경 없는 리팩토링 |
| test | 테스트 추가, 수정 |
| chore | 빌드, 설정 등 기타 변경 |

저장소를 받은 뒤 `git config core.hooksPath .githooks`를 한 번 실행하면 티켓번호가 자동으로 붙습니다.

## PR 제목

`[티켓번호] type: 제목`

- `[MAD-1] feat: 홈 화면 UI 구현`

## 충돌 해결

혼자 해결하기 어려우면 충돌을 발생시킨 사람이 내용을 문서로 정리하고, 상대에게 회의를 요청해 조율합니다.
