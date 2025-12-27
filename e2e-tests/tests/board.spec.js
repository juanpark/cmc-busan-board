// ============================================================
// CMC BUG Board - E2E 테스트 스크립트
// Playwright를 사용한 End-to-End 테스트
// ============================================================

const { test, expect } = require('@playwright/test');

// 테스트에 사용할 사용자 정보
const TEST_USER = {
  email: 'e2etest@example.com',
  password: 'testpass123',
  nickname: 'E2E Tester'
};

// ============================================================
// 테스트 1: 회원가입 테스트
// 목적: 새로운 사용자가 회원가입을 할 수 있는지 확인
// ============================================================
test('회원가입 - 새 사용자 등록', async ({ page }) => {
  // 1. 회원가입 페이지로 이동
  // page.goto(): 지정된 URL로 브라우저를 이동시킴
  await page.goto('/signup');

  // 2. 페이지 제목 확인
  // expect().toContain(): 페이지 제목에 특정 텍스트가 포함되어 있는지 확인
  await expect(page).toHaveTitle(/Sign Up/);

  // 3. 이메일 입력 필드에 값 입력
  // page.fill(): 입력 필드에 텍스트를 입력
  // 'input[name="email"]': CSS 선택자로 name="email"인 input 요소를 찾음
  await page.fill('input[name="email"]', TEST_USER.email);

  // 4. 닉네임 입력
  await page.fill('input[name="nickname"]', TEST_USER.nickname);

  // 5. 비밀번호 입력
  await page.fill('input[name="password"]', TEST_USER.password);

  // 6. 비밀번호 확인 입력
  await page.fill('input[name="confirmPassword"]', TEST_USER.password);

  // 7. 회원가입 버튼 클릭
  // page.click(): 지정된 요소를 클릭
  await page.click('button[type="submit"]');

  // 8. 로그인 페이지로 리다이렉트되었는지 확인
  // toHaveURL(): 현재 URL이 특정 패턴과 일치하는지 확인
  await expect(page).toHaveURL(/.*login\?signup/);

  // 9. 성공 메시지 확인
  // page.locator(): 페이지에서 특정 요소를 찾음
  // toBeVisible(): 해당 요소가 화면에 보이는지 확인
  await expect(page.locator('.alert-success')).toBeVisible();
});

// ============================================================
// 테스트 2: 로그인 테스트
// 목적: 등록된 사용자가 로그인할 수 있는지 확인
// ============================================================
test('로그인 - 등록된 사용자로 로그인', async ({ page }) => {
  // 1. 로그인 페이지로 이동
  await page.goto('/login');

  // 2. 이메일 입력
  await page.fill('input[name="email"]', TEST_USER.email);

  // 3. 비밀번호 입력
  await page.fill('input[name="password"]', TEST_USER.password);

  // 4. 로그인 버튼 클릭
  await page.click('button[type="submit"]');

  // 5. 게시판 페이지로 이동되었는지 확인
  await expect(page).toHaveURL(/.*board/);

  // 6. 네비게이션 바에 사용자 이메일이 표시되는지 확인
  // 로그인 성공 시 상단 네비게이션에 사용자 정보가 표시됨
  await expect(page.locator('.navbar')).toContainText(TEST_USER.email);
});

// ============================================================
// 테스트 3: 게시글 작성 테스트
// 목적: 로그인한 사용자가 새 게시글을 작성할 수 있는지 확인
// ============================================================
test('게시글 작성 - 새 게시글 등록', async ({ page }) => {
  // 1. 먼저 로그인 수행
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');
  await expect(page).toHaveURL(/.*board/);

  // 2. "New Post" 버튼 클릭
  // getByRole(): 접근성 역할(role)로 요소를 찾음 - 더 안정적인 선택 방법
  await page.click('a:has-text("New Post")');

  // 3. 게시글 작성 페이지로 이동 확인
  await expect(page).toHaveURL(/.*posts\/new/);

  // 4. 게시글 제목 입력
  const postTitle = 'E2E 테스트 게시글 ' + Date.now();
  await page.fill('input[name="title"]', postTitle);

  // 5. 게시글 내용 입력
  await page.fill('textarea[name="content"]', '이것은 Playwright E2E 테스트로 작성된 게시글입니다.');

  // 6. 게시글 등록 버튼 클릭
  // 'Create Post' 텍스트를 포함한 버튼을 명확하게 선택
  await page.click('button:has-text("Create Post")');

  // 7. 게시글 상세 페이지로 이동되었는지 확인
  await expect(page).toHaveURL(/.*posts\/\d+/);

  // 8. 작성한 제목이 페이지에 표시되는지 확인
  await expect(page.locator('h2')).toContainText(postTitle);
});

// ============================================================
// 테스트 4: 댓글 작성 테스트
// 목적: 게시글에 댓글을 작성할 수 있는지 확인
// ============================================================
test('댓글 작성 - 게시글에 댓글 등록', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판으로 이동
  await page.goto('/board');

  // 3. 첫 번째 게시글 클릭
  // first(): 여러 요소 중 첫 번째 요소 선택
  await page.locator('.post-card').first().click();

  // 4. 게시글 상세 페이지인지 확인
  await expect(page).toHaveURL(/.*posts\/\d+/);

  // 5. 댓글 내용 입력
  const commentText = 'E2E 테스트 댓글 ' + Date.now();
  await page.fill('textarea[name="content"]', commentText);

  // 6. 댓글 등록 버튼 클릭
  await page.click('button:has-text("Post Comment")');

  // 7. 페이지 새로고침 후 댓글이 표시되는지 확인
  await expect(page.locator('.comment-item')).toContainText(commentText);
});

// ============================================================
// 테스트 5: 로그아웃 테스트
// 목적: 로그인한 사용자가 로그아웃할 수 있는지 확인
// ============================================================
test('로그아웃 - 세션 종료', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');
  await expect(page).toHaveURL(/.*board/);

  // 2. 사용자 드롭다운 메뉴 클릭
  await page.click('.dropdown-toggle:has-text("' + TEST_USER.email + '")');

  // 3. 로그아웃 버튼 클릭
  await page.click('button:has-text("Logout")');

  // 4. 로그인 페이지로 리다이렉트되었는지 확인
  await expect(page).toHaveURL(/.*login\?logout/);

  // 5. 로그아웃 성공 메시지 확인
  await expect(page.locator('.alert-success')).toBeVisible();
});

// ============================================================
// 테스트 6: 카테고리별 게시글 작성 테스트
// 목적: 특정 카테고리를 선택하여 게시글을 작성할 수 있는지 확인
// ============================================================
test('게시글 작성 - 카테고리 선택 (BUG)', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');
  await expect(page).toHaveURL(/.*board/);

  // 2. "New Post" 버튼 클릭
  await page.click('a:has-text("New Post")');

  // 3. 게시글 작성 페이지 확인
  await expect(page).toHaveURL(/.*posts\/new/);

  // 4. 게시글 제목 입력
  const postTitle = 'BUG 카테고리 테스트 ' + Date.now();
  await page.fill('input[name="title"]', postTitle);

  // 5. 게시글 내용 입력
  await page.fill('textarea[name="content"]', '이것은 BUG 카테고리 게시글입니다.');

  // 6. 카테고리 선택 (BUG)
  // selectOption(): 드롭다운에서 옵션 선택
  await page.selectOption('select[name="category"]', 'BUG');

  // 7. 게시글 등록 버튼 클릭
  await page.click('button:has-text("Create Post")');

  // 8. 게시글 상세 페이지로 이동 확인
  await expect(page).toHaveURL(/.*posts\/\d+/);

  // 9. 카테고리 배지가 "Bug"로 표시되는지 확인
  await expect(page.locator('.badge.bg-danger')).toContainText('Bug');
});

// ============================================================
// 테스트 7: 카테고리 필터링 테스트
// 목적: 카테고리 드롭다운으로 게시글을 필터링할 수 있는지 확인
// ============================================================
test('게시판 - 카테고리 필터링', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판 페이지로 이동
  await page.goto('/board');

  // 3. 네비게이션의 Categories 드롭다운 클릭
  await page.click('.nav-link.dropdown-toggle:has-text("Categories")');

  // 4. "Bug" 카테고리 선택
  await page.click('.dropdown-item:has-text("Bug")');

  // 5. URL에 category 파라미터가 포함되었는지 확인
  await expect(page).toHaveURL(/.*category=BUG/);

  // 6. 페이지 제목이 "Bug Posts"로 변경되었는지 확인
  await expect(page.locator('h2')).toContainText('Bug Posts');
});

// ============================================================
// 테스트 8: 북마크 토글 테스트 (게시판)
// 목적: 게시판에서 북마크 버튼을 클릭하여 북마크를 토글할 수 있는지 확인
// ============================================================
test('북마크 - 게시판에서 토글', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판 페이지로 이동
  await page.goto('/board');

  // 3. 첫 번째 게시글의 북마크 버튼 찾기
  const firstCard = page.locator('.post-card').first();
  const bookmarkBtn = firstCard.locator('.btn-bookmark');

  // 4. 북마크 버튼 클릭 (event.stopPropagation으로 카드 클릭 방지됨)
  await bookmarkBtn.click();

  // 5. 잠시 대기 (AJAX 요청 완료)
  await page.waitForTimeout(500);

  // 6. 북마크 버튼이 active 상태가 되었는지 확인 (또는 아이콘 변경)
  // bi-bookmark-fill 아이콘이 표시되어야 함
  await expect(bookmarkBtn.locator('i.bi-bookmark-fill')).toBeVisible();
});

// ============================================================
// 테스트 9: 북마크 페이지 테스트
// 목적: /bookmarks 페이지에서 북마크한 게시글을 볼 수 있는지 확인
// ============================================================
test('북마크 - 북마크 페이지 확인', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 북마크 페이지로 이동
  await page.goto('/bookmarks');

  // 3. 페이지 제목 확인
  await expect(page.locator('h2')).toContainText('My Bookmarks');

  // 4. 북마크 페이지에 게시글이 있거나 빈 상태 메시지가 있는지 확인
  const hasBookmarks = await page.locator('.post-card').count() > 0;
  const hasEmptyState = await page.locator('.empty-state').isVisible();
  expect(hasBookmarks || hasEmptyState).toBeTruthy();
});

// ============================================================
// 테스트 10: 북마크 해제 테스트 (북마크 페이지)
// 목적: 북마크 페이지에서 북마크를 해제하면 카드가 사라지는지 확인
// ============================================================
test('북마크 - 북마크 페이지에서 해제', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 먼저 게시판에서 게시글 북마크
  await page.goto('/board');
  const firstCard = page.locator('.post-card').first();
  const bookmarkBtn = firstCard.locator('.btn-bookmark');

  // 이미 북마크되어 있지 않으면 북마크
  const isBookmarked = await bookmarkBtn.locator('i.bi-bookmark-fill').isVisible();
  if (!isBookmarked) {
    await bookmarkBtn.click();
    await page.waitForTimeout(500);
  }

  // 3. 북마크 페이지로 이동
  await page.goto('/bookmarks');

  // 4. 북마크된 게시글이 있는지 확인
  const bookmarkCount = await page.locator('.post-card').count();
  if (bookmarkCount > 0) {
    // 5. 첫 번째 북마크의 해제 버튼 클릭
    const unbookmarkBtn = page.locator('.post-card').first().locator('.btn-bookmark');
    await unbookmarkBtn.click();

    // 6. 카드가 사라지는 애니메이션 대기
    await page.waitForTimeout(500);

    // 7. 북마크 수가 줄었는지 확인
    const newCount = await page.locator('.post-card').count();
    expect(newCount).toBeLessThan(bookmarkCount);
  }
});

// ============================================================
// 테스트 11: 댓글 답글 작성 테스트
// 목적: 댓글에 답글을 작성할 수 있는지 확인
// ============================================================
test('댓글 답글 - 인라인 폼으로 답글 작성', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판으로 이동
  await page.goto('/board');

  // 3. 첫 번째 게시글 클릭
  await page.locator('.post-card').first().click();

  // 4. 게시글 상세 페이지 확인
  await expect(page).toHaveURL(/.*posts\/\d+/);

  // 5. 댓글이 없으면 먼저 댓글 작성
  const commentCount = await page.locator('.comment-item').count();
  if (commentCount === 0) {
    await page.fill('textarea[name="content"]', '답글 테스트용 댓글 ' + Date.now());
    await page.click('button:has-text("Post Comment")');
    await page.waitForTimeout(500);
  }

  // 6. 첫 번째 댓글의 "Reply" 버튼 클릭 (btn-link 클래스로 구분)
  const replyButton = page.locator('.comment-thread').first().locator('button.btn-link:has-text("Reply")');
  await replyButton.click();

  // 7. 인라인 답글 폼이 나타나는지 확인
  const replyForm = page.locator('.reply-form-container').first();
  await expect(replyForm).toBeVisible();

  // 8. 답글 내용 입력
  const replyText = '테스트 답글 ' + Date.now();
  await replyForm.locator('textarea[name="content"]').fill(replyText);

  // 9. 답글 등록 버튼 클릭
  await replyForm.locator('button:has-text("Reply")').click();

  // 10. 페이지 새로고침 후 답글이 표시되는지 확인
  await page.waitForTimeout(500);
  await expect(page.locator('.comment-reply')).toContainText(replyText);
});

// ============================================================
// 테스트 12: 답글 표시 확인 테스트
// 목적: 답글이 들여쓰기와 수직선으로 표시되는지 확인
// ============================================================
test('댓글 답글 - 들여쓰기 스타일 확인', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판으로 이동하여 게시글 클릭
  await page.goto('/board');
  await page.locator('.post-card').first().click();

  // 3. 답글(.comment-reply)이 있는지 확인
  const replyCount = await page.locator('.comment-reply').count();
  if (replyCount > 0) {
    // 4. 답글의 CSS 스타일 확인 (들여쓰기와 왼쪽 테두리)
    const reply = page.locator('.comment-reply').first();

    // comment-reply 클래스가 적용되어 있으면 CSS로 인해 들여쓰기됨
    await expect(reply).toBeVisible();

    // 왼쪽 테두리(border-left) 스타일이 적용되어 있는지 확인
    const borderLeft = await reply.evaluate(el =>
      window.getComputedStyle(el).borderLeftStyle
    );
    expect(borderLeft).toBe('solid');
  }
});

// ============================================================
// 테스트 13: 답글 폼 취소 테스트
// 목적: 답글 폼의 Cancel 버튼이 폼을 숨기는지 확인
// ============================================================
test('댓글 답글 - 폼 취소', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판으로 이동하여 게시글 클릭
  await page.goto('/board');
  await page.locator('.post-card').first().click();

  // 3. 댓글이 있는지 확인
  const commentCount = await page.locator('.comment-thread').count();
  if (commentCount > 0) {
    // 4. Reply 버튼 클릭 (btn-link 클래스로 구분)
    const replyButton = page.locator('.comment-thread').first().locator('button.btn-link:has-text("Reply")');
    await replyButton.click();

    // 5. 폼이 나타나는지 확인
    const replyForm = page.locator('.reply-form-container').first();
    await expect(replyForm).toBeVisible();

    // 6. Cancel 버튼 클릭
    await replyForm.locator('button:has-text("Cancel")').click();

    // 7. 폼이 숨겨지는지 확인
    await expect(replyForm).not.toBeVisible();
  }
});

// ============================================================
// 테스트 14: 게시글 상세에서 북마크 토글 테스트
// 목적: 게시글 상세 페이지에서 북마크를 토글할 수 있는지 확인
// ============================================================
test('북마크 - 게시글 상세에서 토글', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 게시판으로 이동하여 게시글 클릭
  await page.goto('/board');
  await page.locator('.post-card').first().click();

  // 3. 게시글 상세 페이지 확인
  await expect(page).toHaveURL(/.*posts\/\d+/);

  // 4. 북마크 버튼 찾기 (제목 옆의 큰 버튼)
  const bookmarkBtn = page.locator('.btn-bookmark.btn-lg');

  // 5. 현재 상태 확인 후 토글
  const isBookmarked = await bookmarkBtn.locator('i.bi-bookmark-fill').isVisible();
  await bookmarkBtn.click();
  await page.waitForTimeout(500);

  // 6. 상태가 변경되었는지 확인
  if (isBookmarked) {
    await expect(bookmarkBtn.locator('i.bi-bookmark')).toBeVisible();
  } else {
    await expect(bookmarkBtn.locator('i.bi-bookmark-fill')).toBeVisible();
  }
});

// ============================================================
// 테스트 15: 북마크 페이지 카테고리 필터링 테스트
// 목적: 북마크 페이지에서 카테고리별 필터링이 동작하는지 확인
// ============================================================
test('북마크 - 카테고리 필터링', async ({ page }) => {
  // 1. 로그인
  await page.goto('/login');
  await page.fill('input[name="email"]', TEST_USER.email);
  await page.fill('input[name="password"]', TEST_USER.password);
  await page.click('button[type="submit"]');

  // 2. 북마크 페이지로 이동
  await page.goto('/bookmarks');

  // 3. Categories 드롭다운 클릭
  await page.click('.nav-link.dropdown-toggle:has-text("Categories")');

  // 4. "Bug" 카테고리 선택
  await page.click('.dropdown-item:has-text("Bug")');

  // 5. URL 확인 (북마크 페이지 내에서 필터링)
  await expect(page).toHaveURL(/.*bookmarks.*category=BUG/);

  // 6. 제목 확인
  await expect(page.locator('h2')).toContainText('My Bug Bookmarks');
});
