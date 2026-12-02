(function(root,factory){if(typeof module==='object')module.exports=factory();else root.Catalog=factory()})(this,()=>{
 const report='https://www.svoboda.org/amp/v-rossii-sokraschayut-vyplaty-za-voennye-kontrakty-i-gibelj-na-voyne/33879626.html';
 const regions=[
  {id:'moscow',name:'Москва',value:1900000,date:'2024-07-23',previous:null,period:'23.07.2024',source:'Интерфакс · указ мэра № 58-УМ',url:'https://www.interfax.ru/moscow/972042',note:'Архив объявления: региональная выплата за контракт от года. Актуальность на сегодня не подтверждена.'},
  {id:'spb',name:'Санкт-Петербург',value:1000000,date:'2026-10-22',previous:3500000,period:'Февраль → октябрь 2026',source:'Радио Свобода · обзор региональных решений',url:report,note:'Обычная категория; для беспилотных войск в публикации указан отдельный тариф 3,5 млн. Федеральная часть не включена.'},
  {id:'nso',name:'Новосибирская область',value:1600000,date:'2026-10-22',previous:2500000,period:'Сентябрь → октябрь 2026',source:'Радио Свобода · со ссылкой на МФЦ региона',url:report,note:'Региональная часть с 1 октября 2026. Федеральные 400 тыс. не включены.'},
  {id:'mordovia',name:'Мордовия',value:800000,date:'2026-10-22',previous:3000000,period:'Август → сентябрь 2026',source:'Радио Свобода · обзор региональных решений',url:report,note:'Основная категория новых контрактников с 15 сентября; условия для мобилизованных отличаются.'}
 ];
 const jobs=[['assault','Штурмовик','moscow'],['drone','Оператор БПЛА','spb'],['tank','Танкист','nso'],['sapper','Сапёр','mordovia'],['sniper','Снайпер','moscow'],['signal','Связист','nso'],['rear','Тыловик (не штурм!)','moscow']].map(([id,name,region])=>({id,name,region,median:null,average:null,competition:null}));
 const laws={death:{title:'Указ № 98 · 05.03.2022',url:'https://base.garant.ru/403615454/'},injury:{title:'Постановление № 1534 · 13.11.2024',url:'https://storage.consultant.ru/site20/202411/13/pr_131124-1534.pdf'},disability:{title:'Указ № 968 · 14.11.2024',url:'https://www.consultant.ru/law/hotdocs/86997.html'}};
 const sources=[
  {title:'DeepState Map',url:'https://deepstatemap.live/',text:'Картографический источник о территориальном контроле. Открывается отдельно. Автоматического подсчёта площади в приложении нет.'},
  {title:'Institute for the Study of War',url:'https://understandingwar.org/analysis/russia-ukraine/ukraine-russia-conflict/',text:'Аналитические сводки войны и карты. Ссылка обновлена 30.11.2026; сервер ограничивает автоматическую проверку (HTTP 403). Ряды ISW и DeepState не объединяются в неподтверждённый коэффициент эффективности.'},
  {title:'Важные истории · экономика набора',url:'https://istories.media/stories/2026/06/24/vigrebli-vse-derevni-vokrug-v-rossii-trudnosti-s-naborom-kontraktnikov/',text:'Исследование расходов на набор, 24.06.2026. Число новых контрактов не является числом семей, получивших посмертные выплаты.'},
  {title:'Медуза · график выплат',url:'https://meduza.io/news/2026/10/30/minoborony-rossii-hochet-perenesti-prednovogodnie-vyplaty-voennym-na-yanvar-v-techenie-proshlyh-18-let-dengi-vsegda-vyplachivali-v-dekabre',text:'Публикация 30.10.2026 о планах изменения сроков выплат. Не используется как доказательство фактического перечисления денег.'},
  {title:'Важные истории · беспилотные войска',url:'https://istories.media/stories/2026/04/10/kak-studentov-verbuyut-v-bespilotnie-voiska/',text:'Исследование набора студентов, 10.04.2026. Источник контекста раздела вакансий; не содержит верифицированных медиан гибели по профессиям.'}
 ];
 return {regions,jobs,laws,sources,official:{value:5937,date:'2022-09-21',url:'https://www.rbc.ru/politics/21/09/2022/632ab1759a7947822563d0e8',label:'Заявление С. Шойгу · архив РБК'}};
});
