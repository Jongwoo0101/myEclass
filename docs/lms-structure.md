# eClass 구조 기록

2026-12-18에 로그인한 브라우저에서 직접 확인한 내용입니다. 추측한 값은 "미확인"으로 적었습니다.
`{과목키}`, `{번호}`, `{학번}`은 실제 값 대신 쓴 자리표시입니다.

## 1. 로그인

1. `GET https://ksc.tukorea.ac.kr/sso/login_stand.jsp?returnurl=…`
2. `POST ./login_proc.jsp?returnurl=https://eclass.tukorea.ac.kr/ilos/sso/index.jsp`

| 폼 필드 | 값 |
| --- | --- |
| `internalId` | 암호화한 학번 |
| `internalPw` | 암호화한 비밀번호 |
| `gubun` | `inter` |

암호화는 페이지의 `encryptData(text, timestamp)`가 합니다.

- 평문: `값|현재시각(ms)`. 학번과 비밀번호에 같은 시각을 씁니다.
- 방식: AES-128-CBC, PKCS7, IV는 매번 새로 만든 16바이트
- 결과: `IV + 암호문`을 URL용 Base64로 바꾸고 끝의 `=`를 뗍니다.
- 키: 페이지 스크립트의 `keyHex`. 바뀔 수 있으니 코드에 적지 말고 로그인할 때 페이지에서 읽습니다.

모두 Java 표준 기능(`javax.crypto`, `HttpClient`)으로 하므로 헤드리스 브라우저를 쓰지 않습니다.

로그인 뒤에는 `/ilos/sso/index.jsp` → (리다이렉트) `/ilos/lo/login_sso.acl` → 스크립트의
`document.location.href`로 메인에 도착합니다. 서버 리다이렉트만 따라가면 메인에 닿지 않습니다.
로그인 성공은 메인에 로그아웃 링크(`a[href*=logout.acl]`)가 있는지로 판단합니다.

**미확인:** `login_proc.jsp`가 돌려주는 응답의 모양(성공·실패). 앱은 자동 제출 폼, 스크립트 이동, meta 새로고침을
모두 따라가고 `alert` 문구를 안내로 보여 주도록 만들었습니다.

## 2. 할 일 목록

`POST /ilos/mp/todo_list.acl` 한 번으로 모든 과목의 미완료 항목이 옵니다.

| 파라미터 | 값 |
| --- | --- |
| `todoKjList` | 빈 값이면 전체 과목 |
| `chk_cate` | `ALL` |
| `encoding` | `utf-8` |

| 항목 | 위치 |
| --- | --- |
| 항목 하나 | `div.todo_wrap` (`.no_data` 제외) |
| 과목키, 번호, 분류 | `onclick="goLecture('{과목키}','{번호}','{분류}')"` |
| 제목 | `.todo_title` (앞에 `[과제]` 같은 분류가 붙음) |
| 과목명 | `.todo_subjt` |
| 마감 | `span.todo_date`, 예: `2026.12.18 오후 6:00`. 시험은 `시작 ~ 끝`이라 마지막 날짜를 씀 |

바깥 `div`와 안쪽 `span`의 클래스가 둘 다 `todo_date`라 `span`으로 골라야 합니다.

| eClass 분류 | 앱 |
| --- | --- |
| `report` | 과제 |
| `lecture_weeks` | 온라인강의 |
| `project` | 팀프로젝트 |
| `discuss` | 토론 |
| `test` | 시험 |
| `survey` | 설문 |
| `clicker` | 투표 |

## 3. 원문 바로 가기

`GET /ilos/mp/todo_list_connect.acl?SEQ={번호}&gubun={분류}&KJKEY={과목키}`

과목에 들어간 뒤 해당 항목으로 보내 주는 주소라 "eClass에서 열기"에 씁니다.
**미확인:** 로그인하지 않은 브라우저에서 열면 로그인 뒤 원래 주소로 돌아오는지.

## 4. 과목과 과제

- 과목 목록: 메인 화면의 `em.sub_open`. 과목키는 `kj` 속성, 이름은 글자.
  긴 이름은 글자가 `...`로 잘리므로 `title` 속성(`○○ 강의실 들어가기`)에서 읽습니다.
  정규 과목의 키는 `A`, 비정규 과목은 `N`으로 시작했습니다(확인한 14개 기준).
- 과목 입장: `POST /ilos/st/course/eclass_room2.acl`
  (`KJKEY`, `returnData=json`, `returnURI`, `encoding=utf-8`) → JSON의 `isError`, `returnURL`
- 서버가 "지금 들어간 과목"을 세션에 기억합니다. **과목별 요청은 동시에 보내지 말고 하나씩 처리해야 합니다.**

과제 목록: `POST /ilos/st/course/report_list.acl`
(`start`, `display=1`, `SCH_VALUE`, `ud`(비워도 됨), `ky={과목키}`, `encoding=utf-8`)

| 항목 | 위치 |
| --- | --- |
| 행 | `table.bbslist tbody tr` |
| 과제 번호 | 제목 칸 `onclick`의 `RT_SEQ` |
| 제목 | `.subjt_top` |
| 제출 여부 | 5번째 칸 `img`의 `title` (`제출` 또는 `미제출`) |
| 마감 | 마지막 칸의 `title` |

과제 상세: `GET /ilos/st/course/report_view_form.acl?RT_SEQ={번호}`

| 항목 | 위치 |
| --- | --- |
| 제출방식, 마감일, 지각제출 등 | `table.bbsview`의 `th`와 그 옆 `td` |
| 본문 | `td.textviewer > div` 중 첫 번째 |

첨부파일: `POST /ilos/co/efile_list.acl`
(`ud`, `ky`, `pf_st_flag=2`, `CONTENT_SEQ`, `encoding=utf-8`). `CONTENT_SEQ`는 상세 페이지 스크립트에 있습니다.
같은 호출이 한 페이지에 세 번 나옵니다. 결과를 `#tbody_file`에 붙이는 것이 과제 첨부이고,
`#tbody_file2`와 `#tbody_file3`은 내가 낸 파일입니다. `ud`는 비워도 됩니다.
파일은 `a[href*=efile_download]`의 글자에서 `- 이름.pdf (394.5KB)` 형식으로 읽습니다.

자료가 없는 목록은 `조회할 자료가 없습니다` 한 줄이 옵니다.
**미확인:** 과제가 많아 여러 쪽으로 나뉠 때의 `start` 값. 확인한 과목은 모두 한 쪽이었습니다(최대 8개).
