// Playwright 설정 파일
// Playwright Configuration File
const { defineConfig } = require('@playwright/test');

module.exports = defineConfig({
  // 테스트 파일 위치
  testDir: './tests',

  // 각 테스트의 최대 실행 시간 (30초)
  timeout: 30000,

  // 테스트 실패 시 재시도 횟수
  retries: 0,

  // 리포터 설정 (터미널에 결과 출력)
  reporter: 'list',

  // 브라우저 설정
  use: {
    // 테스트할 기본 URL
    baseURL: 'http://localhost:8080',

    // 브라우저 창을 보이게 할지 여부 (true = 브라우저 보임)
    headless: false,

    // 스크린샷 설정 (실패 시에만 캡처)
    screenshot: 'only-on-failure',

    // 각 동작 사이의 딜레이 (ms) - 테스트 과정을 눈으로 확인하기 위해
    slowMo: 500,
  },

  // 사용할 브라우저
  projects: [
    {
      name: 'chromium',
      use: { browserName: 'chromium' },
    },
  ],
});
