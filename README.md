<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/banner-dark.png">
    <img src="docs/images/banner-light.png" alt="myEclass: 흩어진 eClass 마감을 하늘 한 장에" width="100%">
  </picture>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-21-1F5FBF?style=flat-square" alt="Java 21">
  <img src="https://img.shields.io/badge/JavaFX-21-1F5FBF?style=flat-square" alt="JavaFX 21">
  <img src="https://img.shields.io/badge/macOS-앱_설치_지원-16181D?style=flat-square&logo=apple&logoColor=white" alt="macOS 앱 설치 지원">
  <a href="https://github.com/Jongwoo0101/myEclass/commits/main"><img src="https://img.shields.io/github/last-commit/Jongwoo0101/myEclass?style=flat-square&label=최근%20커밋&color=E8A35C" alt="최근 커밋"></a>
</p>

<p align="center">
  <b>한국공학대학교 eClass의 과제와 강의 마감을 한곳에 모아 주는 데스크탑 앱</b><br>
  과목마다 들어가 확인하던 마감을 시간 순서로 보고, 내 할 일까지 같은 캘린더에서 관리합니다.
</p>

<p align="center">
  <a href="#설치">설치</a> ·
  <a href="#기능">기능</a> ·
  <a href="#빠른-등록">빠른 등록</a> ·
  <a href="#ai-요약">AI 요약</a> ·
  <a href="#단축키">단축키</a> ·
  <a href="#개인정보">개인정보</a> ·
  <a href="#개발">개발</a>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/today-dark.png">
    <img src="docs/images/today-light.png" alt="오늘 화면: 하늘 위의 해와 오늘 마감, 2주 일정, 할 일 목록" width="100%">
  </picture>
</p>

> [!NOTE]
> 학생이 만든 개인 프로젝트이며 학교의 공식 앱이 아닙니다. 화면 속 과목과 과제는 모두 지어낸 예시입니다.

## 설치

JDK 21이 필요합니다.

```bash
git clone https://github.com/Jongwoo0101/myEclass.git
cd myEclass
./gradlew installApp
```

`/Applications/myEclass.app`이 생깁니다. Java가 앱 안에 들어 있어, 설치한 뒤에는 터미널 없이 앱 아이콘으로 엽니다.

설치하지 않고 바로 실행하려면 `./gradlew run`을 씁니다. 학교 계정이 없어도 첫 화면의 **예시로 둘러보기**로 전체 화면을 볼 수 있습니다.

<details>
<summary>업데이트와 삭제</summary>
<br>

- **업데이트:** 앱을 종료하고 새 코드를 받은 뒤 `./gradlew installApp`을 다시 실행합니다. 저장된 할 일과 설정은 그대로입니다.
- **삭제:** 앱을 휴지통으로 옮깁니다. 데이터까지 지우려면 `~/Library/Application Support/myEclass/` 폴더도 지웁니다.

</details>

## 기능

<table>
  <tr>
    <td width="50%" valign="top">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="docs/images/calendar-dark.png">
        <img src="docs/images/calendar-light.png" alt="12월 캘린더와 선택한 날의 할 일">
      </picture>
      <p><b>캘린더</b><br>과제와 내 할 일을 한 달 단위로 봅니다. 내 할 일은 끌어서 다른 날로 옮깁니다.</p>
    </td>
    <td width="50%" valign="top">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="docs/images/quick-dark.png">
        <img src="docs/images/quick-light.png" alt="한 줄로 적은 할 일에서 날짜, 시각, 과목을 알아낸 모습">
      </picture>
      <p><b>빠른 등록</b><br>한 줄로 적으면 날짜, 시각, 과목을 알아서 나눕니다.</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="docs/images/summary-dark.png">
        <img src="docs/images/summary-light.png" alt="과제 상세 화면의 AI 요약과 체크리스트">
      </picture>
      <p><b>AI 요약</b><br>긴 과제 안내문을 해야 할 일, 제출 방법, 주의할 점, 체크리스트로 정리합니다.</p>
    </td>
    <td width="50%" valign="top">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="docs/images/today-light.png">
        <img src="docs/images/today-dark.png" alt="밤하늘이 나오는 다크 모드의 오늘 화면">
      </picture>
      <p><b>시간을 따라가는 하늘</b><br>해와 달이 실제 시각의 자리에 있습니다. 하늘을 끌면 하루를 미리 넘겨 봅니다.</p>
    </td>
  </tr>
</table>

- **자동 동기화:** 기본 30분마다 새 과제를 확인합니다. 간격은 메뉴 막대의 파일 > 자동 동기화에서 바꿉니다.
- **인터넷 없이 보기:** 한 번 동기화하면 로그인하지 않아도 저장된 내용을 볼 수 있습니다.
- **비정규 과목 분리:** 법정의무교육 같은 과목은 목록 맨 아래에 따로 묶습니다.
- **macOS 설정 반영:** 라이트·다크 모드와 '동작 줄이기'를 따릅니다.

## 빠른 등록

`⌘N`을 누르고 말하듯 적습니다.

| 이렇게 적으면 | 이렇게 등록됩니다 |
| --- | --- |
| `내일 오후 3시 자료구조 복습` | 내일 15:00, 자료구조 복습 |
| `12/24 발표 준비` | 12월 24일, 발표 준비 |
| `다음 주 수요일 멘토링` | 다음 주 수요일, 멘토링 |
| `금요일 저녁 7시 회식` | 금요일 19:00, 회식 |

"3시"처럼 오전·오후를 적지 않은 1~7시는 오후로 봅니다.

## AI 요약

Groq의 무료 API를 씁니다.

1. <https://console.groq.com/keys>에서 키를 만듭니다.
2. 앱에서 과제를 열고 **요약하기**를 누릅니다.
3. 처음 한 번만 키를 붙여 넣습니다. 키는 macOS 키체인에 저장됩니다.

요약은 버튼을 눌렀을 때만 만들고, 결과는 저장해 두고 다시 씁니다. 환경변수 `GROQ_API_KEY`가 있으면 그 값을 먼저 씁니다. 모델은 `settings.json`의 `groqModel`로 바꿉니다(기본 `openai/gpt-oss-120b`).

## 단축키

| 키 | 동작 |
| --- | --- |
| <kbd>⌘</kbd> <kbd>N</kbd> | 새 할 일 |
| <kbd>⌘</kbd> <kbd>1</kbd> ~ <kbd>4</kbd> | 오늘, 할 일, 캘린더, 완료한 일 |
| <kbd>⌘</kbd> <kbd>F</kbd> | 검색 |
| <kbd>⌘</kbd> <kbd>R</kbd> | 새로고침 |
| <kbd>⌘</kbd> <kbd>O</kbd> | 열어 둔 항목을 eClass에서 열기 |
| <kbd>⌘</kbd> <kbd>Z</kbd> | 내 할 일 변경 취소 |
| <kbd>⌥</kbd> <kbd>⌘</kbd> <kbd>S</kbd> | 사이드바 보기/가리기 |
| <kbd>⌘</kbd> <kbd>=</kbd> / <kbd>-</kbd> / <kbd>0</kbd> | 글자 크게 / 작게 / 원래 크기 |

## 개인정보

- **비밀번호와 쿠키는 저장하지 않습니다.** 비밀번호는 로그인할 때만 쓰고, 쿠키는 앱이 켜져 있는 동안만 메모리에 둡니다. 그래서 앱을 켤 때마다 다시 로그인합니다.
- **API 키는 macOS 키체인에만 둡니다.** 파일에 적지 않습니다.
- **AI 요약에는 과제 이름, 과목, 안내문, 첨부파일 이름만 보냅니다.** 학번과 이름은 보내지 않습니다.

나머지 데이터는 내 컴퓨터의 `~/Library/Application Support/myEclass/`에 본인만 읽을 수 있는 권한으로 저장됩니다.

| 파일 | 내용 | 로그아웃하면 |
| --- | --- | --- |
| `eclass.json` | 마지막으로 동기화한 과목과 과제 | 지움 |
| `tasks.json` | 직접 등록한 할 일 | 남김 |
| `summaries.json` | AI 요약과 체크 표시 | 남김 |
| `settings.json` | 동기화 간격, 모델 | 남김 |

## 개발

```bash
./gradlew run      # 실행
./gradlew test     # 테스트
```

```mermaid
flowchart LR
    A[eClass] -->|로그인 auth| B[수집 crawler]
    B --> C[동기화 sync]
    C <--> D[(저장 storage)]
    C --> E[화면 ui]
    F[내 할 일] --> D
    E <-->|요약하기| G[AI 요약 ai]
```

<details>
<summary>폴더 구조</summary>

```text
src/main/java/com/myeclass/
├── app/        시작점, 구현체 조립(AppContext)
├── config/     학교 주소, 설정, API 키, 키체인
├── auth/       학교 통합 로그인(암호화, 자동 이동)
├── crawler/    HTTP 클라이언트(요청 간격), eClass HTML 해석
├── sync/       저장된 내용 먼저 보여 주기, 주기 동기화
├── model/      과제·할 일, 마감 계산, 목록 조건, 한 줄 입력 해석
├── storage/    JSON 파일 저장
├── ai/         Groq 요약과 요약 저장
└── ui/
    ├── motion/     스프링 움직임
    ├── common/     줄, 아이콘, 완료 버튼, 알림
    ├── today/      하늘 화면
    └── list/ calendar/ detail/ quick/ login/ main/
src/test/resources/fixtures/   실제 구조에 지어낸 내용을 넣은 테스트용 HTML
docs/lms-structure.md          실제 eClass에서 확인한 구조
```

</details>

<details>
<summary>학교 페이지가 바뀌었을 때</summary>
<br>

1. 바뀐 페이지의 HTML에서 이름, 학번, 과목 코드를 지우고 `src/test/resources/fixtures/`에 반영합니다.
2. 목록과 상세는 `EclassParsers`, 로그인은 `SsoPage`를 고칩니다.
3. `./gradlew test`로 확인합니다.

eClass의 페이지 구조는 [docs/lms-structure.md](docs/lms-structure.md)에 정리했습니다.

</details>
