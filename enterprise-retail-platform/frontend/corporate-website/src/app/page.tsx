import type { Metadata } from "next";
import LocalizedHomePage, {
  generateMetadata as generateLocalizedMetadata,
} from "./[locale]/page";
import { LocaleDocumentSync } from "@/components/common/LocaleDocumentSync";

export const dynamic = "force-dynamic";

export async function generateMetadata(): Promise<Metadata> {
  return generateLocalizedMetadata({ params: Promise.resolve({ locale: "en" }) });
}

export default function RootPage() {
  return (
    <div lang="en" dir="ltr" className="min-h-screen">
      <LocaleDocumentSync locale="en" dir="ltr" />
      <LocalizedHomePage params={Promise.resolve({ locale: "en" })} />
    </div>
  );
}
