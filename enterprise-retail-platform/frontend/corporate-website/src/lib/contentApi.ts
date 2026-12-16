import axios from "axios";
import type { ContentPage, ContentSection } from "@/types/content";

class ContentApiClient {
  private client = axios.create({
    baseURL: "/api/v1/content",
    timeout: 30000,
  });

  async getPage(slug: string, locale = "en"): Promise<ContentPage> {
    const { data } = await this.client.get<{ data: ContentPage }>(
      `/pages/${slug}`,
      { params: { locale } },
    );
    return data.data;
  }

  async getSection(
    pageId: string,
    sectionId: string,
    locale = "en",
  ): Promise<ContentSection> {
    const { data } = await this.client.get<{ data: ContentSection }>(
      `/pages/${pageId}/sections/${sectionId}`,
      { params: { locale } },
    );
    return data.data;
  }

  subscribe(
    pageId: string,
    sectionIds: string[],
    onUpdate: (section: ContentSection) => void,
    locale = "en",
  ): () => void {
    if (typeof window === "undefined" || typeof EventSource === "undefined") {
      return () => undefined;
    }

    const params = new URLSearchParams({
      pageId,
      sectionIds: sectionIds.join(","),
      locale,
    });
    const url = `/api/v1/content/stream?${params.toString()}`;
    const es = new EventSource(url);
    let errorCount = 0;
    es.onmessage = (e: MessageEvent) => {
      errorCount = 0;
      const patch = JSON.parse(e.data) as {
        sectionId: string;
        section: ContentSection;
      };
      onUpdate(patch.section);
    };
    es.onerror = () => {
      errorCount += 1;
      if (errorCount >= 2 || es.readyState === EventSource.CLOSED) {
        es.close();
      }
    };
    return () => es.close();
  }
}

export const contentApi = new ContentApiClient();
