// Local OpenUI example programs, without a network connection or model key.
export function demo(messages:any[]) {
  const input=messages.at(-1).content;
  const photo=Array.isArray(input)&&input.some(p=>p.type==="image_url");
  const q=String(typeof input==="string"?input:input[0]?.text||"").slice(0,160);
  let title="장소 찾기", body="지도에서 위치와 영업시간을 확인해 보세요. 예약이 필요하시면 매장 상세 화면에서 예약 또는 전화 버튼을 확인해 주세요.", term=q;
  if(photo) {
    title="사진을 첨부하셨습니다";body="사진 분석은 AI 서버 연결 후 이용하실 수 있습니다. 체험 중에는 장소 이름을 글자로 입력해 주세요.";term="";
  } else if(/휠체어|장애|무장애|엘리베이터/.test(q)){
    title="방문 전 접근성 확인";body="전화로 이렇게 확인해 보세요. “입구에 계단이 있나요? 휠체어로 이동할 수 있는 출입구와 화장실이 있나요?”";
  } else if(/공항|택시|지하철|버스|이동|서울역/.test(q)){
    title="이동 방법 비교";body=/공항/.test(q)?"인천공항에서 서울역으로 가신다면 공항철도 직통열차와 일반열차를 비교해 보세요. 짐이 많으시면 택시도 고려해 보세요. 출발 터미널과 시간을 확인해 주세요.":"지도에서 출발지와 목적지를 선택하고 대중교통과 택시의 이동 시간을 비교해 보세요.";term=/서울역/.test(q)?"서울역":q;
  } else if(/쿠폰|할인/.test(q)){
    title="쿠폰 사용 전 확인";body="장소 상세에서 쿠폰이 있는지 확인하고, 사용 기한과 최소 주문 금액을 살펴보세요. 현장 결제와 온라인 예약의 적용 조건이 다를 수 있습니다.";term=q==="주변 쿠폰"?"주변 카페":q;
  } else if(/호텔|숙박|숙소/.test(q)){
    title="숙소 예약 준비";body="체크인 날짜와 인원, 객실 수를 정한 뒤 취소 기한과 추가 요금을 확인해 주세요. “짐을 체크인 전에 맡길 수 있을까요?”";
  } else if(/전화|식당|예약|맛집|restaurant/i.test(q)){
    title="전화 예약 문구";body="“안녕하세요. 오늘 저녁 7시에 두 명 예약할 수 있을까요? 창가 자리도 가능한가요?”\n\n영어로는 “Could I book a table for two at 7 tonight, preferably by the window?”입니다. 시간과 인원은 예시입니다. 통화나 예약은 진행되지 않았습니다.";term=q==="식당 전화 예약"?"주변 음식점":q;
  }
  const program='root = Col([heading, info, note])\nheading = Title('+JSON.stringify(title)+', "lg")\ninfo = Card([Text('+JSON.stringify(body)+')'+(term?', Link("네이버 지도에서 확인하기 ↗", "https://map.naver.com/p/search/'+encodeURIComponent(term)+'")':'')+'])\nnote = Caption("체험용 안내 · 실시간 조회 및 예약 전")';
  return new Response("data: "+JSON.stringify({choices:[{delta:{content:program}}]})+"\n\ndata: [DONE]\n\n",{headers:{"Content-Type":"text/event-stream"}});
}
