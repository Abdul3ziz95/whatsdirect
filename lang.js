/* ===== واتس مباشر — نظام اللغات (عربي/إنجليزي) ===== */
(function () {
  "use strict";
  var KEY = 'wd_lang';
  var APP_VERSION = '4.2';
  var lang = 'ar';
  try { if (localStorage.getItem(KEY) === 'en') lang = 'en'; } catch (e) {}

  /* أسماء الدول بالإنجليزية — بنفس ترتيب القائمة الأصلية (240 دولة) */
  var EN_COUNTRIES = {
    AF: "Afghanistan", AX: "Åland Islands", AL: "Albania", DZ: "Algeria", AS: "American Samoa",
    AD: "Andorra", AO: "Angola", AI: "Anguilla", AQ: "Antarctica", AG: "Antigua and Barbuda",
    AR: "Argentina", AM: "Armenia", AW: "Aruba", AU: "Australia", AT: "Austria",
    AZ: "Azerbaijan", BS: "Bahamas", BH: "Bahrain", BD: "Bangladesh", BB: "Barbados",
    BY: "Belarus", BE: "Belgium", BZ: "Belize", BJ: "Benin", BM: "Bermuda",
    BT: "Bhutan", BO: "Bolivia", BQ: "Bonaire", BA: "Bosnia and Herzegovina", BW: "Botswana",
    BR: "Brazil", IO: "British Indian Ocean Territory", VG: "British Virgin Islands", BN: "Brunei", BG: "Bulgaria",
    BF: "Burkina Faso", BI: "Burundi", KH: "Cambodia", CM: "Cameroon", CA: "Canada",
    CV: "Cape Verde", KY: "Cayman Islands", CF: "Central African Republic", TD: "Chad", CL: "Chile",
    CN: "China", CX: "Christmas Island", CC: "Cocos Islands", CO: "Colombia", KM: "Comoros",
    CG: "Congo", CD: "DR Congo", CK: "Cook Islands", CR: "Costa Rica", HR: "Croatia",
    CU: "Cuba", CW: "Curaçao", CY: "Cyprus", CZ: "Czechia", DK: "Denmark",
    DJ: "Djibouti", DM: "Dominica", DO: "Dominican Republic", EC: "Ecuador", EG: "Egypt",
    SV: "El Salvador", GQ: "Equatorial Guinea", ER: "Eritrea", EE: "Estonia", SZ: "Eswatini",
    ET: "Ethiopia", FK: "Falkland Islands", FO: "Faroe Islands", FJ: "Fiji", FI: "Finland",
    FR: "France", GF: "French Guiana", PF: "French Polynesia", GA: "Gabon", GM: "Gambia",
    GE: "Georgia", DE: "Germany", GH: "Ghana", GI: "Gibraltar", GR: "Greece",
    GL: "Greenland", GD: "Grenada", GP: "Guadeloupe", GU: "Guam", GT: "Guatemala",
    GG: "Guernsey", GN: "Guinea", GW: "Guinea-Bissau", GY: "Guyana", HT: "Haiti",
    HN: "Honduras", HK: "Hong Kong", HU: "Hungary", IS: "Iceland", IN: "India",
    ID: "Indonesia", IR: "Iran", IQ: "Iraq", IE: "Ireland", IM: "Isle of Man",
    IL: "Israel", IT: "Italy", CI: "Côte d’Ivoire", JM: "Jamaica", JP: "Japan",
    JE: "Jersey", JO: "Jordan", KZ: "Kazakhstan", KE: "Kenya", KI: "Kiribati",
    XK: "Kosovo", KW: "Kuwait", KG: "Kyrgyzstan", LA: "Laos", LV: "Latvia",
    LB: "Lebanon", LS: "Lesotho", LR: "Liberia", LY: "Libya", LI: "Liechtenstein",
    LT: "Lithuania", LU: "Luxembourg", MO: "Macao", MK: "North Macedonia", MG: "Madagascar",
    MW: "Malawi", MY: "Malaysia", MV: "Maldives", ML: "Mali", MT: "Malta",
    MH: "Marshall Islands", MQ: "Martinique", MR: "Mauritania", MU: "Mauritius", YT: "Mayotte",
    MX: "Mexico", FM: "Micronesia", MD: "Moldova", MC: "Monaco", MN: "Mongolia",
    ME: "Montenegro", MS: "Montserrat", MA: "Morocco", MZ: "Mozambique", MM: "Myanmar",
    NA: "Namibia", NR: "Nauru", NP: "Nepal", NL: "Netherlands", NC: "New Caledonia",
    NZ: "New Zealand", NI: "Nicaragua", NE: "Niger", NG: "Nigeria", NU: "Niue",
    NF: "Norfolk Island", KP: "North Korea", MP: "Northern Mariana Islands", NO: "Norway", OM: "Oman",
    PK: "Pakistan", PW: "Palau", PS: "Palestine", PA: "Panama", PG: "Papua New Guinea",
    PY: "Paraguay", PE: "Peru", PH: "Philippines", PL: "Poland", PT: "Portugal",
    PR: "Puerto Rico", QA: "Qatar", RE: "Réunion", RO: "Romania", RU: "Russia",
    RW: "Rwanda", BL: "Saint Barthélemy", SH: "Saint Helena", KN: "Saint Kitts and Nevis", LC: "Saint Lucia",
    MF: "Saint Martin", PM: "Saint Pierre and Miquelon", VC: "Saint Vincent and the Grenadines", WS: "Samoa", SM: "San Marino",
    ST: "São Tomé and Príncipe", SA: "Saudi Arabia", SN: "Senegal", RS: "Serbia", SC: "Seychelles",
    SL: "Sierra Leone", SG: "Singapore", SX: "Sint Maarten", SK: "Slovakia", SI: "Slovenia",
    SB: "Solomon Islands", SO: "Somalia", ZA: "South Africa", KR: "South Korea", SS: "South Sudan",
    ES: "Spain", LK: "Sri Lanka", SD: "Sudan", SR: "Suriname", SJ: "Svalbard",
    SE: "Sweden", CH: "Switzerland", SY: "Syria", TW: "Taiwan", TJ: "Tajikistan",
    TZ: "Tanzania", TH: "Thailand", TL: "Timor-Leste", TG: "Togo", TK: "Tokelau",
    TO: "Tonga", TT: "Trinidad and Tobago", TN: "Tunisia", TR: "Turkey", TM: "Turkmenistan",
    TC: "Turks and Caicos Islands", TV: "Tuvalu", UG: "Uganda", UA: "Ukraine", AE: "United Arab Emirates",
    GB: "United Kingdom", US: "United States", UY: "Uruguay", UZ: "Uzbekistan", VU: "Vanuatu",
    VA: "Vatican City", VE: "Venezuela", VN: "Vietnam", VI: "U.S. Virgin Islands", WF: "Wallis and Futuna",
    EH: "Western Sahara", YE: "Yemen", ZM: "Zambia", ZW: "Zimbabwe"
  };

  var DICT = {
    ar: {
      appName: 'واتس مباشر', callsTitle: 'سجل المكالمات',
      menu: 'القائمة', refreshLog: 'تحديث السجل', back: 'رجوع', clear: 'مسح', sideMenu: 'القائمة الجانبية',
      version: 'الإصدار {v}', footer: 'مجاني • بدون إعلانات • بدون حساب',
      installBanner: 'ثبّت التطبيق على شاشتك الرئيسية', install: 'تثبيت', menuInstall: 'تثبيت التطبيق',
      country: 'الدولة', phoneLabel: 'رقم الهاتف (المفتاح قابل للتعديل)', dialAria: 'مفتاح الدولة',
      phonePh: '5XXXXXXXX', messageLabel: 'الرسالة (اختياري)', send: 'إرسال عبر واتساب',
      navCompose: 'مراسلة', navCalls: 'سجل المكالمات',
      chipAll: 'الكل', chipIn: 'واردة', chipOut: 'صادرة', chipMiss: 'فائتة',
      menuAbout: 'حول التطبيق', menuPrivacy: 'سياسة الخصوصية', menuFaq: 'الأسئلة الشائعة',
      menuContact: 'تواصل معنا', menuShare: 'مشاركة التطبيق', langToggle: 'English',
      chooseCountry: 'اختر الدولة', searchPh: 'ابحث باسم الدولة أو المفتاح...', popular: '⭐ الدول الشائعة',
      results: '{n} نتيجة', resultsOne: 'نتيجة واحدة', noResults: 'لا توجد نتائج لـ «{q}»',
      customCode: 'مفتاح مخصص', chooseOrEnter: 'اختر الدولة أو أدخل المفتاح',
      typeIn: 'واردة', typeOut: 'صادرة', typeMiss: 'فائتة',
      typeVoicemail: 'بريد صوتي', typeRejected: 'مرفوضة', typeBlocked: 'محظورة',
      today: 'اليوم', yesterday: 'أمس',
      reading: 'جاري قراءة سجل المكالمات...', readError: 'تعذر قراءة السجل',
      emptyAll: 'لا توجد مكالمات', emptyFilter: 'لا توجد مكالمات في هذا التصنيف',
      waAria: 'مراسلة عبر واتساب',
      bcTitle: 'فعّل سجل المكالمات',
      bcBody: 'ثبّت تطبيق أندرويد لتظهر مكالماتك الواردة والصادرة والفائتة — مع زر واتساب لكل رقم.',
      bcBtn: '⬇ تثبيت التطبيق APK',
      bcMini: 'أنت الآن على نسخة الويب — راسل أي رقم فوراً دون حفظه في جهات الاتصال.',
      permTitle: 'السماح بقراءة سجل المكالمات',
      permBody: 'لعرض سجل مكالماتك، يحتاج التطبيق صلاحية واحدة فقط: قراءة سجل المكالمات.<br>تبقى البيانات على هاتفك ولا تُرسل لأي خادم.',
      permBtn: 'السماح بالوصول',
      deniedTitle: 'تم رفض الصلاحية',
      deniedBody: 'بدون صلاحية قراءة سجل المكالمات لا يمكن عرض السجل.<br>يمكنك منحها يدوياً من إعدادات التطبيق.',
      retry: 'إعادة المحاولة', settings: 'فتح الإعدادات',
      snackAlready: 'أنت تستخدم التطبيق بالفعل ✓', snackDownload: '⬇️ بدأ تنزيل التطبيق...',
      snackNeedCode: '⚠️ أدخل مفتاح الدولة', snackBadPhone: '⚠️ رقم الهاتف غير صحيح',
      snackBadIntl: '⚠️ الرقم الدولي غير صحيح', snackOpening: '✓ جاري فتح واتساب...',
      snackBadNumber: '⚠️ رقم غير صالح للواتساب', snackFilled: '✓ تم تعبئة الرقم — أضف رسالتك وأرسل',
      snackCopied: '✓ تم نسخ الرابط — شاركه أينما تريد',
      aboutLead: 'راسل أي رقم على واتساب فوراً — دون حفظه في جهات الاتصال. أدخل الرقم، اكتب رسالتك، وأرسل.',
      f1: '💬 مراسلة مباشرة بدون حفظ الأرقام',
      f2: '🌍 كل دول العالم مع بحث ذكي بالعربي',
      f3: '📞 سجل المكالمات مع زر واتساب لكل رقم (نسخة أندرويد)',
      f4: '📴 يعمل دون إنترنت',
      f5: '🔒 خصوصية تامة — بياناتك على جهازك فقط',
      tagFree: 'مجاني 100%', tagNoAds: 'بدون إعلانات', tagNoAccount: 'بدون حساب',
      contactDev: 'تواصل مع المطوّر ↗',
      privacyHead: 'خصوصيتك أولاً 🔒', privacyUpdated: 'آخر تحديث: ديسمبر 2026',
      p1: '📱 <b>بياناتك على جهازك:</b> الإعدادات تُحفظ محلياً فقط ولا تُرسل إلى أي خادم.',
      p2: '👤 <b>بدون حسابات:</b> لا بريد، لا تسجيل، لا اشتراك.',
      p3: '📞 <b>سجل المكالمات (نسخة أندرويد):</b> يُقرأ لحظياً من نظام هاتفك بعد موافقتك، يُعرض أمامك فقط ولا يُخزَّن ولا يُشارك مع أي جهة.',
      p4: '📇 <b>جهات الاتصال لا تُلمس:</b> لا تُحفظ أرقام في دليل الهاتف ولا تُقرأ جهات اتصالك.',
      p5: '✉️ <b>الإرسال بيدك:</b> يفتح واتساب والرسالة جاهزة، وأنت من يؤكد الإرسال.',
      p6: '🔗 <b>روابط خارجية:</b> زر «تواصل معنا» يفتح صفحة المطوّر في المتصفح.',
      p7: '🚫 <b>صفر تتبع:</b> لا إعلانات، لا أدوات تحليل، لا ملفات تعريف ارتباط.',
      q1: 'هل التطبيق مجاني فعلاً؟', a1: 'نعم، مجاني بالكامل — بدون إعلانات، بدون اشتراكات، وبدون حساب.',
      q2: 'لماذا لا يعمل سجل المكالمات في المتصفح؟', a2: 'المتصفحات تمنع الوصول إلى سجل المكالمات لأسباب خصوصية. ثبّت تطبيق APK لتفعيل الميزة (أندرويد فقط).',
      q3: 'كيف أثبّت ملف APK؟', a3: 'نزّله من زر «تثبيت التطبيق»، افتح الملف، واسمح بالتثبيت من مصادر غير معروفة عند الطلب. ثوانٍ وينتهي.',
      q4: 'هل تُحفظ الأرقام في جهات الاتصال؟', a4: 'لا. التطبيق لا يكتب في دليل الهاتف إطلاقاً — وهذا هدفه الأساسي.',
      q5: 'هل تُرسل الرسائل تلقائياً؟', a5: 'لا. يفتح واتساب والرسالة جاهزة، وأنت تضغط إرسال بنفسك.',
      q6: 'واتساب أم واتساب أعمال؟', a6: 'إذا كان التطبيقان مثبتين معاً، سيخيّرك النظام بينهما عند كل إرسال.',
      q7: 'هل يعمل على آيفون؟', a7: 'نسخة الويب تعمل كاملة على Safari — أضفها للشاشة الرئيسية. سجل المكالمات غير متاح على iOS لأي تطبيق.',
      q8: 'كيف أحدّث التطبيق؟', a8: 'نزّل أحدث APK وثبّته فوق القديم مباشرة — التوقيع ثابت وبياناتك تبقى كما هي.',
      menuSettings: 'الإعدادات',
      cfTitle: 'المراسلة السريعة',
      cfDesc: 'عند انتهاء مكالمة واردة أو صادرة أو فائتة، إن كان الرقم غير محفوظ في جهات اتصالك، يظهر إشعار «مراسلة سريعة» في ستار الإشعارات مع علامة على أيقونة التطبيق. اضغط الإشعار لفتح واتساب بالرقم فورًا — يختفي الإشعار والعلامة عند الضغط عليه أو عند فتح التطبيق. الأرقام المحفوظة في جهات اتصالك لا تُظهر أي إشعار، ولا حاجة لأي إذن لقراءة جهات الاتصال.',
      cfToggle: 'تفعيل المراسلة السريعة',
      cfPermPhone: 'حالة الهاتف ورقم المتصل',
      cfPermNotif: 'الإشعارات',
      cfPermLog: 'قراءة سجل المكالمات (لالتقاط الرقم ومعرفة إن كان محفوظًا)',
      cfGrant: 'منح الأذونات',
      cfStatusOn: 'الميزة تعمل — إشعار بعد كل مكالمة من رقم غير محفوظ',
      cfStatusOff: 'الميزة متوقفة',
      cfStatusMissing: 'أكمل منح الأذونات لتعمل الميزة',
      cfDenied: '⚠️ رُفض أحد الأذونات — الميزة متوقفة والتطبيق يعمل طبيعيًا',
      cfEnabled: '✓ تم تفعيل المراسلة السريعة',
      cfDisabled: 'تم إيقاف المراسلة السريعة',
      cfWebOnly: 'هذه الميزة متاحة في تطبيق أندرويد فقط',
      cfPrivacy: '🔒 الرقم يُستخدم لفتح واتساب فقط — لا يُخزَّن ولا يُرسل لأي خادم.',
      cfPreviewTitle: 'مراسلة سريعة',
      cfPreviewBody: 'رقم غير محفوظ — راسله عبر واتساب',
      cfBadgeNote: 'تظهر علامة على أيقونة التطبيق حتى تفتح الإشعار أو التطبيق.',
      granted: 'ممنوح ✓',
      notGranted: 'غير ممنوح',
      defaultMsg: 'السلام عليكم'
    },
    en: {
      appName: 'WhatsDirect', callsTitle: 'Call Log',
      menu: 'Menu', refreshLog: 'Refresh log', back: 'Back', clear: 'Clear', sideMenu: 'Side menu',
      version: 'Version {v}', footer: 'Free • No ads • No account',
      installBanner: 'Install the app on your home screen', install: 'Install', menuInstall: 'Install the app',
      country: 'Country', phoneLabel: 'Phone number (code is editable)', dialAria: 'Country code',
      phonePh: '5XXXXXXXX', messageLabel: 'Message (optional)', send: 'Send via WhatsApp',
      navCompose: 'Message', navCalls: 'Call Log',
      chipAll: 'All', chipIn: 'Incoming', chipOut: 'Outgoing', chipMiss: 'Missed',
      menuAbout: 'About', menuPrivacy: 'Privacy Policy', menuFaq: 'FAQ',
      menuContact: 'Contact us', menuShare: 'Share app', langToggle: 'العربية',
      chooseCountry: 'Choose a country', searchPh: 'Search by country name or code...', popular: '⭐ Popular countries',
      results: '{n} results', resultsOne: '1 result', noResults: 'No results for “{q}”',
      customCode: 'Custom code', chooseOrEnter: 'Choose a country or enter a code',
      typeIn: 'Incoming', typeOut: 'Outgoing', typeMiss: 'Missed',
      typeVoicemail: 'Voicemail', typeRejected: 'Rejected', typeBlocked: 'Blocked',
      today: 'Today', yesterday: 'Yesterday',
      reading: 'Reading call log...', readError: 'Could not read the call log',
      emptyAll: 'No calls', emptyFilter: 'No calls in this category',
      waAria: 'Message on WhatsApp',
      bcTitle: 'Enable the call log',
      bcBody: 'Install the Android app to see your incoming, outgoing and missed calls — with a WhatsApp button for every number.',
      bcBtn: '⬇ Install the APK',
      bcMini: 'You are on the web version — message any number instantly without saving it to your contacts.',
      permTitle: 'Allow call log access',
      permBody: 'To show your call log, the app needs just one permission: read the call log.<br>Your data stays on your phone and is never sent to any server.',
      permBtn: 'Allow access',
      deniedTitle: 'Permission denied',
      deniedBody: 'Without the call log permission the log cannot be displayed.<br>You can grant it manually from the app settings.',
      retry: 'Try again', settings: 'Open settings',
      snackAlready: 'You are already using the app ✓', snackDownload: '⬇️ Download started...',
      snackNeedCode: '⚠️ Enter the country code', snackBadPhone: '⚠️ Invalid phone number',
      snackBadIntl: '⚠️ Invalid international number', snackOpening: '✓ Opening WhatsApp...',
      snackBadNumber: '⚠️ Number not valid for WhatsApp', snackFilled: '✓ Number filled in — add your message and send',
      snackCopied: '✓ Link copied — share it anywhere',
      aboutLead: 'Message any number on WhatsApp instantly — without saving it to your contacts. Enter the number, type your message, and send.',
      f1: '💬 Direct messaging without saving numbers',
      f2: '🌍 Every country worldwide with smart search (Arabic & English)',
      f3: '📞 Call log with a WhatsApp button for every number (Android version)',
      f4: '📴 Works offline',
      f5: '🔒 Total privacy — your data stays on your device only',
      tagFree: '100% free', tagNoAds: 'No ads', tagNoAccount: 'No account',
      contactDev: 'Contact the developer ↗',
      privacyHead: 'Your privacy first 🔒', privacyUpdated: 'Last updated: December 2026',
      p1: '📱 <b>Your data stays on your device:</b> settings are stored locally only and never sent to any server.',
      p2: '👤 <b>No accounts:</b> no email, no sign-up, no subscription.',
      p3: '📞 <b>Call log (Android version):</b> read live from your phone’s system after your consent, shown only to you, never stored and never shared with anyone.',
      p4: '📇 <b>Contacts untouched:</b> no numbers are saved to your phone book and your contacts are never read.',
      p5: '✉️ <b>You press send:</b> WhatsApp opens with the message ready, and you confirm sending yourself.',
      p6: '🔗 <b>External links:</b> the “Contact us” button opens the developer’s page in the browser.',
      p7: '🚫 <b>Zero tracking:</b> no ads, no analytics, no cookies.',
      q1: 'Is the app really free?', a1: 'Yes, completely free — no ads, no subscriptions, and no account.',
      q2: 'Why doesn’t the call log work in the browser?', a2: 'Browsers block access to the call log for privacy reasons. Install the APK to enable the feature (Android only).',
      q3: 'How do I install the APK?', a3: 'Download it from the “Install the app” button, open the file, and allow installation from unknown sources when prompted. Done in seconds.',
      q4: 'Are numbers saved to my contacts?', a4: 'No. The app never writes to your phone book — that is its whole purpose.',
      q5: 'Are messages sent automatically?', a5: 'No. WhatsApp opens with the message ready, and you tap send yourself.',
      q6: 'WhatsApp or WhatsApp Business?', a6: 'If both apps are installed, the system lets you choose between them every time you send.',
      q7: 'Does it work on iPhone?', a7: 'The web version works fully on Safari — add it to your home screen. The call log is not available on iOS for any app.',
      q8: 'How do I update the app?', a8: 'Download the latest APK and install it right over the old one — the signature is unchanged and your data stays as it is.',
      menuSettings: 'Settings',
      cfTitle: 'Quick message',
      cfDesc: 'After an incoming, outgoing or missed call ends, if the number isn’t saved in your contacts, a “Quick message” notification appears in the shade with a badge on the app icon. Tap it to open WhatsApp with that number instantly — the notification and badge clear when you tap it or open the app. Numbers saved in your contacts never trigger a notification, and no contacts permission is required.',
      cfToggle: 'Enable quick message',
      cfPermPhone: 'Phone state & caller number',
      cfPermNotif: 'Notifications',
      cfPermLog: 'Read call log (to capture the number and check if it’s saved)',
      cfGrant: 'Grant permissions',
      cfStatusOn: 'Active — a notification after each call from an unsaved number',
      cfStatusOff: 'Feature is off',
      cfStatusMissing: 'Grant the remaining permissions to activate',
      cfDenied: '⚠️ A permission was denied — feature stays off, app works normally',
      cfEnabled: '✓ Quick message enabled',
      cfDisabled: 'Quick message disabled',
      cfWebOnly: 'This feature is available in the Android app only',
      cfPrivacy: '🔒 The number is used only to open WhatsApp — never stored or sent to any server.',
      cfPreviewTitle: 'Quick message',
      cfPreviewBody: 'Unsaved number — message via WhatsApp',
      cfBadgeNote: 'A badge shows on the app icon until you open the notification or the app.',
      granted: 'Granted ✓',
      notGranted: 'Not granted',
      defaultMsg: 'Hello'
    }
  };

  function t(key, vars) {
    var d = DICT[lang] || DICT.ar;
    var s = (d[key] !== undefined) ? d[key] : (DICT.ar[key] !== undefined ? DICT.ar[key] : key);
    if (vars) for (var p in vars) s = s.split('{' + p + '}').join(String(vars[p]));
    return s;
  }
  function results(n) { return (lang === 'en' && n === 1) ? t('resultsOne') : t('results', { n: n }); }
  function countryName(iso, arName) { return lang === 'en' ? (EN_COUNTRIES[iso] || arName) : arName; }
  function locale() { return lang === 'ar' ? 'ar-SA-u-ca-gregory-nu-latn' : 'en-GB'; }
  function norm(s) {
    s = (s || '').toLowerCase().trim();
    if (lang === 'ar') s = s.replace(/[أإآ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه').replace(/[\u064B-\u0652]/g, '');
    return s;
  }
  function sortKey(n) { var x = norm(n); return lang === 'ar' ? x.replace(/^ال/, '') : x; }
  function syncDoc() {
    var h = document.documentElement;
    h.lang = lang; h.dir = (lang === 'ar') ? 'rtl' : 'ltr'; h.setAttribute('data-lang', lang);
    document.title = t('appName');
    var m = document.querySelector('meta[name="apple-mobile-web-app-title"]');
    if (m) m.setAttribute('content', t('appName'));
  }
  function applyStatic(root) {
    root = root || document;
    var i, els;
    els = root.querySelectorAll('[data-i18n]');
    for (i = 0; i < els.length; i++) els[i].textContent = t(els[i].getAttribute('data-i18n'));
    els = root.querySelectorAll('[data-i18n-html]');
    for (i = 0; i < els.length; i++) els[i].innerHTML = t(els[i].getAttribute('data-i18n-html'));
    els = root.querySelectorAll('[data-i18n-ph]');
    for (i = 0; i < els.length; i++) els[i].setAttribute('placeholder', t(els[i].getAttribute('data-i18n-ph')));
    els = root.querySelectorAll('[data-i18n-aria]');
    for (i = 0; i < els.length; i++) els[i].setAttribute('aria-label', t(els[i].getAttribute('data-i18n-aria')));
  }
  function init() { syncDoc(); applyStatic(); }
  function set(l) {
    lang = (l === 'en') ? 'en' : 'ar';
    try { localStorage.setItem(KEY, lang); } catch (e) {}
    init();
    var ev;
    try { ev = new CustomEvent('langchange', { detail: { lang: lang } }); }
    catch (e) { ev = document.createEvent('CustomEvent'); ev.initCustomEvent('langchange', false, false, { lang: lang }); }
    document.dispatchEvent(ev);
  }
  function toggle() { set(lang === 'ar' ? 'en' : 'ar'); }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();

  window.Lang = {
    get: function () { return lang; },
    dir: function () { return lang === 'ar' ? 'rtl' : 'ltr'; },
    t: t, set: set, toggle: toggle, init: init, applyStatic: applyStatic,
    results: results, countryName: countryName, locale: locale, norm: norm, sortKey: sortKey,
    defaultMessage: function () { return t('defaultMsg'); },
    otherBadge: function () { return lang === 'ar' ? 'EN' : 'AR'; },
    version: APP_VERSION
  };
})();
