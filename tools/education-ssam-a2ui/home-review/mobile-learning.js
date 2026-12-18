/* Presentation shared by the existing mobile learning routes. */
(() => {
  const section = document.getElementById('section-view');
  if (!section) return;
  const paths = {
    '수학': 'M3 20h18L3 2v18zM7 16h7L7 9v7z',
    '영어': 'M3 20 10 4l7 16M6 14h8M18 10h4m-2-2v8',
    '국어': 'M3 5c4-1 7 0 9 2 2-2 5-3 9-2v14c-4-1-7 0-9 2-2-2-5-3-9-2zM12 7v14',
    '과학': 'M9 3h6m-5 0v7l-6 9a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2l-6-9V3M7 16h10',
    '사회': 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM2 12h20M12 2c-5 5-5 15 0 20 5-5 5-15 0-20z',
    '자료': 'M5 2h10l4 4v16H5zM14 2v5h5M8 12h8m-8 4h8',
    '홈': 'M2 11 12 2l10 9M5 10v11h14V10',
    '내 수업': 'M3 7h18v14H3zM8 7V3h8v4',
    '문제집': 'M3 5c4-1 7 0 9 2 2-2 5-3 9-2v14c-4-1-7 0-9 2-2-2-5-3-9-2zM12 7v14',
    '학교족보': 'M3 9 12 3l9 6M5 10v10m5-10v10m4-10v10m5-10v10M2 21h20',
    '함께': 'M8 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM2 21v-2a6 6 0 0 1 12 0v2M16 5a4 4 0 0 1 0 8m1 2a5 5 0 0 1 5 5v1',
    '용돈미션': 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM8 9l2 7 2-6 2 6 2-7M7 12h10',
    '알림': 'M18 9a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9M9 21h6',
    '메뉴': 'M3 6h18M3 12h18M3 18h18'
  };
  const svg = name => '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="' +
    (paths[name] || paths['자료']) + '"/></svg>';
  const glyph = name => {
    const el = document.createElement('span');
    el.className = 'learn-glyph';
    el.setAttribute('aria-hidden', 'true');
    el.innerHTML = svg(name);
    return el;
  };

  function addBookShowcase() {
    const firstBlock = section.querySelector(':scope > .cat-block');
    if (!firstBlock || typeof catalogue === 'undefined' || typeof cover !== 'function') return;
    const showcase = document.createElement('section');
    showcase.className = 'learn-showcase';
    showcase.innerHTML = '<div class="learn-showcase-head"><h2>대표 교재</h2>' +
      '<button type="button" data-cat-action="shelf">서가 보기 ›</button></div>' +
      '<div class="learn-book-rail"></div>';
    const rail = showcase.querySelector('.learn-book-rail');
    data.forEach(([subject], i) => {
      const book = catalogue[subject]?.[0];
      if (!book) return;
      const button = document.createElement('button');
      button.type = 'button';
      button.dataset.catAction = 'book';
      button.dataset.catId = i + ',0';
      button.innerHTML = cover(i, 0);
      const title = document.createElement('strong');
      title.textContent = book.title;
      const meta = document.createElement('small');
      meta.textContent = subject + (book.publisher ? ' · ' + book.publisher : '');
      button.append(title, meta);
      rail.append(button);
    });
    if (rail.children.length) firstBlock.before(showcase);
  }

  function decorate() {
    const route = currentMobileRoute();
    section.dataset.learningRoute = route;
    const head = section.querySelector(':scope > .cat-head');
    if (!head || head.dataset.learningReady || section.hidden) return;
    head.dataset.learningReady = 'true';
    const menu = document.createElement('button');
    menu.type = 'button';
    menu.className = 'learn-menu';
    menu.setAttribute('aria-label', '전체 메뉴');
    menu.dataset.navMenu = '';
    menu.innerHTML = svg('메뉴');
    head.append(menu);

    section.querySelectorAll('.cat-grid [data-cat-action=subject]').forEach(button => {
      if (!button.querySelector('.learn-glyph')) button.prepend(glyph(button.dataset.catId));
    });
    // Course names are not book titles, so use a subject symbol in course rows.
    section.querySelectorAll('.cat-row[data-cat-action=course] .cover').forEach(img => {
      const subject = img.parentElement.querySelector('.cat-muted')?.textContent.split(' · ')[0];
      img.replaceWith(glyph(subject));
    });
    section.querySelectorAll('.cat-row[data-school-action=exam]').forEach(row => {
      if (!row.querySelector('.learn-glyph')) row.prepend(glyph('자료'));
    });
    if (route === 'timed') {
      section.querySelectorAll('.time-card').forEach(card => {
        const weeks = Number(card.querySelector('h2')?.textContent.match(/^(\d+)주/)?.[1]);
        const done = Number(card.querySelector('.time-meta')?.textContent.match(/(\d+)\/\d+주/)?.[1] || 0);
        if (!weeks || card.querySelector('.learn-track')) return;
        const track = document.createElement('div');
        track.className = 'learn-track';
        track.setAttribute('aria-hidden', 'true');
        for (let i = 0; i < weeks; i++) {
          const segment = document.createElement('i');
          if (i < done) segment.className = 'done';
          track.append(segment);
        }
        card.querySelector('h2').after(track);
      });
    }
    section.querySelectorAll('.mission-card .mission-meta').forEach(note => {
      const match = note.textContent.match(/^(승인 대기|응원 모집|진행 중|달성 · 지급 대기|지급 완료|승인 반려|기간 종료)/);
      if (!match) return;
      const badge = document.createElement('span');
      badge.className = 'learn-status';
      badge.textContent = match[0];
      note.replaceChildren(badge, document.createTextNode(note.textContent.slice(match[0].length)));
    });
    if (route === 'books' || route === 'discover') addBookShowcase();

    const coverEl = section.querySelector(':scope > .cat-cover');
    if (coverEl && ['book-detail', 'scope', 'preview'].includes(route)) {
      const title = coverEl.nextElementSibling;
      const note = title?.nextElementSibling;
      if (title?.tagName === 'H2' && note) {
        const hero = document.createElement('div');
        hero.className = 'learn-hero';
        const copy = document.createElement('div');
        coverEl.before(hero);
        if (route === 'preview') {
          hero.append(glyph('자료'));
        } else {
          hero.append(coverEl);
        }
        copy.append(title, note);
        hero.append(copy);
        if (route === 'preview') coverEl.remove();
      }
    }
  }

  // Route renderers replace the section contents after filters and actions.
  new MutationObserver(decorate).observe(section, {childList: true});
  addEventListener('hashchange', () => queueMicrotask(decorate));
  decorate();

  const content = document.getElementById('content');
  const title = document.getElementById('title');
  function decorateMenu() {
    if (title?.textContent !== '전체 메뉴' || !content) return;
    const items = [...content.querySelectorAll(':scope > .nav-menu-item')];
    if (!items.length || items[0].dataset.menuReady) return;
    const groups = {0: '서비스', 6: '학습 과정', 10: '설정과 도구'};
    items.forEach((item, i) => {
      item.dataset.menuReady = 'true';
      const label = item.textContent.trim();
      const key = Object.keys(paths).find(k => label === k || label.startsWith(k + ' ')) || '자료';
      const icon = document.createElement('span');
      icon.className = 'learn-sheet-icon';
      icon.setAttribute('aria-hidden', 'true');
      icon.innerHTML = svg(key);
      item.prepend(icon);
      if (groups[i]) {
        const heading = document.createElement('h3');
        heading.className = 'learn-menu-group';
        heading.textContent = groups[i];
        item.before(heading);
      }
    });
  }
  if (content) new MutationObserver(decorateMenu).observe(content, {childList: true});
})();
