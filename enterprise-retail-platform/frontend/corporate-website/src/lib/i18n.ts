export const SUPPORTED_LOCALES = ["en", "ar"] as const;
export type Locale = (typeof SUPPORTED_LOCALES)[number];

export interface LocaleMeta {
  code: Locale;
  name: string;
  nativeName: string;
  dir: "ltr" | "rtl";
  hreflang: string;
}

export const LOCALE_REGISTRY: Record<Locale, LocaleMeta> = {
  en: {
    code: "en",
    name: "English",
    nativeName: "English",
    dir: "ltr",
    hreflang: "en",
  },
  ar: {
    code: "ar",
    name: "Arabic",
    nativeName: "العربية",
    dir: "rtl",
    hreflang: "ar",
  },
};

export function isValidLocale(value: string): value is Locale {
  return (SUPPORTED_LOCALES as readonly string[]).includes(value);
}

export function getLocaleMeta(locale: string): LocaleMeta {
  return isValidLocale(locale) ? LOCALE_REGISTRY[locale] : LOCALE_REGISTRY.en;
}

export function isRtlLocale(locale: string): boolean {
  return getLocaleMeta(locale).dir === "rtl";
}

export function localePath(locale: Locale, path: string): string {
  const clean = path.startsWith("/") ? path : `/${path}`;
  if (clean === "/") return `/${locale}`;
  return `/${locale}${clean}`;
}

export interface Dictionary {
  brandName: string;
  positioningLabel: string;
  positioningTagline: string;
  nav: {
    company: string;
    business: string;
    brands: string;
    gccPresence: string;
    news: string;
    careers: string;
    resources: string;
    partnerships: string;
    contact: string;
    admin: string;
    search: string;
  };
  hero: {
    eyebrow: string;
    title: string;
    subtitle: string;
    primaryCta: string;
    secondaryCta: string;
  };
  sections: {
    introEyebrow: string;
    introTitle: string;
    introBody: string;
    overviewTitle: string;
    overviewSubtitle: string;
    universeTitle: string;
    universeSubtitle: string;
    businessesTitle: string;
    businessesSubtitle: string;
    brandsTitle: string;
    brandsSubtitle: string;
    gccTitle: string;
    gccSubtitle: string;
    capabilitiesTitle: string;
    capabilitiesSubtitle: string;
    visionTitle: string;
    missionTitle: string;
    valuesTitle: string;
    leadershipTitle: string;
    leadershipSubtitle: string;
    cultureTitle: string;
    cultureSubtitle: string;
    sustainabilityTitle: string;
    sustainabilitySubtitle: string;
    resourcesTitle: string;
    resourcesSubtitle: string;
    newsTitle: string;
    newsSubtitle: string;
    careersTitle: string;
    careersSubtitle: string;
    enquiryTitle: string;
    enquirySubtitle: string;
  };
  actions: {
    discoverMore: string;
    viewAll: string;
    exploreBusiness: string;
    exploreBrand: string;
    submitEnquiry: string;
    applyNow: string;
    download: string;
    searchPlaceholder: string;
    visualMode: string;
    directoryMode: string;
    switchTheme: string;
    switchLanguage: string;
    backToHome: string;
  };
  empty: {
    businessesTitle: string;
    businessesDesc: string;
    brandsTitle: string;
    brandsDesc: string;
    locationsTitle: string;
    locationsDesc: string;
    newsTitle: string;
    newsDesc: string;
    careersTitle: string;
    careersDesc: string;
    leadershipTitle: string;
    leadershipDesc: string;
    resourcesTitle: string;
    resourcesDesc: string;
    sustainabilityTitle: string;
    sustainabilityDesc: string;
  };
  gccCountries: {
    SA: string;
    AE: string;
    QA: string;
    KW: string;
    BH: string;
    OM: string;
  };
  footer: {
    ecosystem: string;
    company: string;
    governance: string;
    rights: string;
    privacy: string;
    terms: string;
    cookies: string;
    accessibility: string;
  };
}

const EN_DICT: Dictionary = {
  brandName: "CORPORATE ECOSYSTEM",
  positioningLabel: "THE CORPORATE ECOSYSTEM",
  positioningTagline:
    "One organisation. Multiple businesses. Connected brands. Unlimited possibilities.",
  nav: {
    company: "Company",
    business: "Businesses",
    brands: "Brands",
    gccPresence: "GCC Presence",
    news: "News & Insights",
    careers: "Careers",
    resources: "Resources",
    partnerships: "Partnerships",
    contact: "Contact Us",
    admin: "Command Centre",
    search: "Search",
  },
  hero: {
    eyebrow: "THE CORPORATE ECOSYSTEM",
    title: "Building a Stronger Tomorrow",
    subtitle:
      "One organisation. Multiple businesses. Connected brands. Unlimited possibilities.",
    primaryCta: "Explore Ecosystem",
    secondaryCta: "Partner With Us",
  },
  sections: {
    introEyebrow: "Corporate Headquarters",
    introTitle: "A Unified Corporate Ecosystem",
    introBody:
      "Our digital headquarters connects the parent organisation, independent business divisions, brand portfolio, regional operations, governance, and partnerships into a single structured platform.",
    overviewTitle: "Organisation Overview",
    overviewSubtitle:
      "Designed for clarity across business divisions, brands, governance, and regional stakeholders.",
    universeTitle: "Interactive Business Universe",
    universeSubtitle:
      "Explore how the parent organisation connects to independent business divisions, associated brands, capabilities, and verified locations.",
    businessesTitle: "Business Portfolio",
    businessesSubtitle:
      "Independent business divisions operating with dedicated capabilities, brands, and regional presence.",
    brandsTitle: "Brand Portfolio",
    brandsSubtitle:
      "Discover connected brands managed centrally and linked directly to their parent business divisions.",
    gccTitle: "GCC Regional Presence",
    gccSubtitle:
      "Explore verified offices, facilities, and business operations across the Gulf Cooperation Council.",
    capabilitiesTitle: "Capabilities & Services",
    capabilitiesSubtitle:
      "Structured capabilities and operational services published through the central corporate CMS.",
    visionTitle: "Vision & Mission",
    missionTitle: "Our Mission",
    valuesTitle: "Core Values",
    leadershipTitle: "Leadership & Governance",
    leadershipSubtitle:
      "Executive leadership, board oversight, and published governance frameworks.",
    cultureTitle: "People & Culture",
    cultureSubtitle:
      "Workplace values, learning and development, and career pathways across our organisation.",
    sustainabilityTitle: "Sustainability & Social Impact",
    sustainabilitySubtitle:
      "Environmental stewardship, community engagement, and published corporate responsibility initiatives.",
    resourcesTitle: "Corporate Intelligence Centre",
    resourcesSubtitle:
      "Official corporate profiles, annual reports, governance documents, and approved publications.",
    newsTitle: "Latest News & Insights",
    newsSubtitle:
      "Corporate announcements, business updates, press releases, and regional perspectives.",
    careersTitle: "Careers & Talent",
    careersSubtitle:
      "Explore verified opportunities across our business divisions and regional offices.",
    enquiryTitle: "Partnerships & Business Enquiries",
    enquirySubtitle:
      "Connect with our corporate development, commercial, supplier, or regional teams.",
  },
  actions: {
    discoverMore: "Discover More",
    viewAll: "View All",
    exploreBusiness: "Explore Business",
    exploreBrand: "View Brand Profile",
    submitEnquiry: "Submit Enquiry",
    applyNow: "Apply Now",
    download: "Download Document",
    searchPlaceholder: "Search businesses, brands, news, locations...",
    visualMode: "Visual Ecosystem",
    directoryMode: "Directory View",
    switchTheme: "Toggle theme",
    switchLanguage: "العربية",
    backToHome: "Back to Home",
  },
  empty: {
    businessesTitle: "No published business divisions yet",
    businessesDesc:
      "Business divisions appear here once authored, reviewed, and published in the Corporate Command Centre.",
    brandsTitle: "No published brands yet",
    brandsDesc:
      "Brand profiles appear here once created and published in the Corporate Command Centre.",
    locationsTitle: "No verified locations published for this selection",
    locationsDesc:
      "Only verified organisational offices and facilities published in the CMS are displayed here.",
    newsTitle: "No published articles yet",
    newsDesc:
      "Corporate announcements and insights will appear here once published.",
    careersTitle: "No open vacancies at this time",
    careersDesc:
      "Published roles across our business divisions will appear here when available.",
    leadershipTitle: "Leadership profiles pending publication",
    leadershipDesc:
      "Authorised leadership and board profiles will appear here once approved and published.",
    resourcesTitle: "No public corporate documents published yet",
    resourcesDesc:
      "Approved corporate reports, policies, and presentations will appear here once published.",
    sustainabilityTitle: "Sustainability initiatives pending publication",
    sustainabilityDesc:
      "Verified sustainability reports and initiatives will appear here once published.",
  },
  gccCountries: {
    SA: "Saudi Arabia",
    AE: "United Arab Emirates",
    QA: "Qatar",
    KW: "Kuwait",
    BH: "Bahrain",
    OM: "Oman",
  },
  footer: {
    ecosystem: "Ecosystem",
    company: "Organisation",
    governance: "Governance & Legal",
    rights: "All rights reserved.",
    privacy: "Privacy Policy",
    terms: "Terms & Conditions",
    cookies: "Cookie Policy",
    accessibility: "Accessibility",
  },
};

const AR_DICT: Dictionary = {
  brandName: "المنظومة المؤسسية",
  positioningLabel: "المنظومة المؤسسية",
  positioningTagline:
    "مؤسسة واحدة. أعمال متعددة. علامات تجارية مترابطة. إمكانات بلا حدود.",
  nav: {
    company: "الشركة",
    business: "قطاعات الأعمال",
    brands: "العلامات التجارية",
    gccPresence: "التواجد الخليجي",
    news: "الأخبار والرؤى",
    careers: "الوظائف",
    resources: "المركز المعرفي",
    partnerships: "الشراكات",
    contact: "تواصل معنا",
    admin: "مركز التحكم",
    search: "بحث",
  },
  hero: {
    eyebrow: "المنظومة المؤسسية",
    title: "نبني غداً أقوى",
    subtitle:
      "مؤسسة واحدة. أعمال متعددة. علامات تجارية مترابطة. إمكانات بلا حدود.",
    primaryCta: "استكشف المنظومة",
    secondaryCta: "كن شريكاً معنا",
  },
  sections: {
    introEyebrow: "المقر الرقمي المؤسسي",
    introTitle: "منظومة مؤسسية موحدة",
    introBody:
      "يربط مقرنا الرقمي المؤسسة الأم وقطاعات الأعمال المستقلة ومحفظة العلامات التجارية والعمليات الإقليمية والحوكمة والشراكات في منصة واحدة متكاملة.",
    overviewTitle: "نظرة عامة على المؤسسة",
    overviewSubtitle:
      "مصممة لتوفير الوضوح عبر قطاعات الأعمال والعلامات التجارية والحوكمة والشركاء الإقليميين.",
    universeTitle: "عالم الأعمال التفاعلي",
    universeSubtitle:
      "استكشف كيف ترتبط المؤسسة الأم بقطاعات الأعمال المستقلة والعلامات التجارية والقدرات والمواقع المعتمدة.",
    businessesTitle: "محفظة الأعمال",
    businessesSubtitle:
      "قطاعات أعمال مستقلة تعمل بقدرات متخصصة وعلامات تجارية وحضور إقليمي.",
    brandsTitle: "محفظة العلامات التجارية",
    brandsSubtitle:
      "اكتشف العلامات التجارية المترابطة المدارة مركزياً والمرتبطة بقطاعات الأعمال.",
    gccTitle: "التواجد الإقليمي في دول الخليج",
    gccSubtitle:
      "استكشف المكاتب والمنشآت والعمليات المعتمدة في دول مجلس التعاون الخليجي.",
    capabilitiesTitle: "القدرات والخدمات",
    capabilitiesSubtitle:
      "قدرات وخدمات تشغيلية منشورة عبر نظام إدارة المحتوى المؤسسي المركزي.",
    visionTitle: "الرؤية والرسالة",
    missionTitle: "رسالتنا",
    valuesTitle: "القيم الجوهرية",
    leadershipTitle: "القيادة والحوكمة",
    leadershipSubtitle:
      "القيادة التنفيذية ومجلس الإدارة وأطر الحوكمة المنشورة.",
    cultureTitle: "الأفراد والثقافة",
    cultureSubtitle:
      "قيم بيئة العمل والتطوير المهني ومسارات التوظيف في مؤسستنا.",
    sustainabilityTitle: "الاستدامة والأثر الاجتماعي",
    sustainabilitySubtitle:
      "المبادرات البيئية والمجتمعية وممارسات الأعمال المسؤولة المنشورة.",
    resourcesTitle: "مركز المعلومات المؤسسية",
    resourcesSubtitle:
      "الملفات التعريفية الرسمية والتقارير السنوية ووثائق الحوكمة المعتمدة.",
    newsTitle: "أحدث الأخبار والرؤى",
    newsSubtitle:
      "البيانات المؤسسية وأخبار قطاعات الأعمال والإصدارات الصحفية.",
    careersTitle: "الوظائف والمواهب",
    careersSubtitle:
      "استكشف الفرص الوظيفية المعتمدة عبر قطاعات الأعمال والمكاتب الإقليمية.",
    enquiryTitle: "الشراكات والاستفسارات التجارية",
    enquirySubtitle:
      "تواصل مع فرق تطوير الأعمال والشراكات والموردين والعمليات الإقليمية.",
  },
  actions: {
    discoverMore: "اكتشف المزيد",
    viewAll: "عرض الكل",
    exploreBusiness: "استكشف القطاع",
    exploreBrand: "عرض ملف العلامة",
    submitEnquiry: "إرسال الاستفسار",
    applyNow: "قدّم الآن",
    download: "تحميل المستند",
    searchPlaceholder: "ابحث في الأعمال، العلامات، الأخبار، المواقع...",
    visualMode: "العرض التفاعلي",
    directoryMode: "عرض الدليل",
    switchTheme: "تبديل المظهر",
    switchLanguage: "English",
    backToHome: "العودة للرئيسية",
  },
  empty: {
    businessesTitle: "لا توجد قطاعات أعمال منشورة بعد",
    businessesDesc:
      "تظهر قطاعات الأعمال هنا فور إعدادها ومراجعتها ونشرها من مركز التحكم المؤسسي.",
    brandsTitle: "لا توجد علامات تجارية منشورة بعد",
    brandsDesc:
      "تظهر ملفات العلامات التجارية هنا فور إنشائها ونشرها من مركز التحكم.",
    locationsTitle: "لا توجد مواقع معتمدة منشورة لهذا الاختيار",
    locationsDesc:
      "يتم عرض المكاتب والمنشآت المعتمدة والمنشورة في نظام إدارة المحتوى فقط.",
    newsTitle: "لا توجد مقالات منشورة بعد",
    newsDesc: "ستظهر الأخبار والبيانات المؤسسية هنا فور نشرها.",
    careersTitle: "لا توجد شواغر وظيفية متاحة حالياً",
    careersDesc:
      "ستظهر الفرص الوظيفية المعتمدة عبر قطاعات الأعمال هنا عند توفرها.",
    leadershipTitle: "ملفات القيادة قيد النشر",
    leadershipDesc:
      "ستظهر ملفات القيادة ومجلس الإدارة المعتمدة هنا فور الموافقة عليها ونشرها.",
    resourcesTitle: "لا توجد وثائق مؤسسية منشورة بعد",
    resourcesDesc:
      "ستظهر التقارير والسياسات والعروض المعتمدة هنا فور نشرها.",
    sustainabilityTitle: "مبادرات الاستدامة قيد النشر",
    sustainabilityDesc:
      "ستظهر تقارير ومبادرات الاستدامة المعتمدة هنا فور نشرها.",
  },
  gccCountries: {
    SA: "المملكة العربية السعودية",
    AE: "الإمارات العربية المتحدة",
    QA: "قطر",
    KW: "الكويت",
    BH: "البحرين",
    OM: "عُمان",
  },
  footer: {
    ecosystem: "المنظومة",
    company: "المؤسسة",
    governance: "الحوكمة والشؤون القانونية",
    rights: "جميع الحقوق محفوظة.",
    privacy: "سياسة الخصوصية",
    terms: "الشروط والأحكام",
    cookies: "سياسة ملفات الارتباط",
    accessibility: "إمكانية الوصول",
  },
};

const DICTIONARIES: Record<Locale, Dictionary> = {
  en: EN_DICT,
  ar: AR_DICT,
};

export function getDictionary(locale: string): Dictionary {
  return isValidLocale(locale) ? DICTIONARIES[locale] : DICTIONARIES.en;
}
