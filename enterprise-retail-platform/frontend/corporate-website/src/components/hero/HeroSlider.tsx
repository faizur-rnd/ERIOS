"use client";

import { useEffect, useState } from "react";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { AccentCTA } from "@/components/content/AccentCTA";
import { HERO_SLIDES } from "@/lib/siteContent";

export interface HeroSlide {
  heading: string;
  supporting: string;
  ctaLabel: string;
  ctaHref: string;
  imageUrl: string;
}

interface HeroSliderProps {
  slides?: HeroSlide[];
}

export function HeroSlider({ slides: customSlides }: HeroSliderProps) {
  const slides = customSlides && customSlides.length > 0 ? customSlides : HERO_SLIDES;
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);
  const prefersReduced = useReducedMotion();
  const safeIndex = index % slides.length;
  const slide = slides[safeIndex];

  useEffect(() => {
    if (paused || prefersReduced || slides.length <= 1) return;
    const id = window.setInterval(() => {
      setIndex((current) => (current + 1) % slides.length);
    }, 5000);
    return () => window.clearInterval(id);
  }, [paused, prefersReduced, slides.length]);

  const goTo = (next: number) => {
    setIndex((next + slides.length) % slides.length);
  };

  return (
    <section
      className="relative isolate flex min-h-screen items-center overflow-hidden bg-[var(--corp-deep-slate,#263746)]"
      aria-roledescription="carousel"
      aria-label="Company highlights"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      onFocus={() => setPaused(true)}
      onBlur={() => setPaused(false)}
    >
      <div className="absolute inset-0 z-0" aria-hidden="true">
        <AnimatePresence mode="sync">
          <motion.div
            key={slide.heading + safeIndex}
            initial={prefersReduced ? { opacity: 1 } : { opacity: 0, scale: 1.04 }}
            animate={{ opacity: 1, scale: 1 }}
            exit={prefersReduced ? { opacity: 0 } : { opacity: 0 }}
            transition={{ duration: 0.9, ease: [0.22, 1, 0.36, 1] }}
            className="absolute inset-0 bg-cover bg-no-repeat"
            style={{
              backgroundImage: `url('${slide.imageUrl}')`,
              backgroundPosition: "center 35%",
            }}
          />
        </AnimatePresence>
        <div className="absolute inset-0 bg-gradient-to-r from-[rgba(38,55,70,0.95)] via-[rgba(38,55,70,0.75)] to-[rgba(38,55,70,0.2)]" />
      </div>

      <div className="container relative z-10 px-6 py-24 md:px-10 lg:py-32">
        <AnimatePresence mode="wait">
          <motion.div
            key={safeIndex}
            initial={prefersReduced ? { opacity: 1 } : { opacity: 0, y: 18 }}
            animate={{ opacity: 1, y: 0 }}
            exit={prefersReduced ? { opacity: 0 } : { opacity: 0, y: -10 }}
            transition={{ duration: 0.55, ease: [0.22, 1, 0.36, 1] }}
            className="max-w-3xl"
          >
            <h1 className="mb-6 text-5xl font-medium leading-tight text-white md:text-6xl lg:text-7xl">
              {slide.heading}
            </h1>
            <p className="mb-8 text-xl tracking-wide text-white/90 md:text-2xl">
              {slide.supporting}
            </p>
            <AccentCTA href={slide.ctaHref} label={slide.ctaLabel} />
          </motion.div>
        </AnimatePresence>

        {slides.length > 1 ? (
          <div
            className="mt-12 flex items-center gap-4"
            role="group"
            aria-label="Slide controls"
          >
            <button
              type="button"
              onClick={() => goTo(safeIndex - 1)}
              className="grid h-10 w-10 place-items-center rounded-full border border-white/30 text-white transition-colors hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--corp-deep-slate,#263746)]"
              aria-label="Previous slide"
            >
              <ChevronLeft className="h-5 w-5 rtl:rotate-180" aria-hidden="true" />
            </button>
            <div className="flex items-center gap-2">
              {slides.map((item, slideIndex) => (
                <button
                  key={item.heading + slideIndex}
                  type="button"
                  aria-pressed={slideIndex === safeIndex}
                  aria-label={`Go to slide ${slideIndex + 1}`}
                  onClick={() => goTo(slideIndex)}
                  className={`h-2.5 rounded-full transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--corp-deep-slate,#263746)] ${
                    slideIndex === safeIndex
                      ? "w-8 bg-[var(--corp-accent,#b77d5b)]"
                      : "w-2.5 bg-white/40 hover:bg-white/70"
                  }`}
                />
              ))}
            </div>
            <button
              type="button"
              onClick={() => goTo(safeIndex + 1)}
              className="grid h-10 w-10 place-items-center rounded-full border border-white/30 text-white transition-colors hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--corp-deep-slate,#263746)]"
              aria-label="Next slide"
            >
              <ChevronRight className="h-5 w-5 rtl:rotate-180" aria-hidden="true" />
            </button>
          </div>
        ) : null}
      </div>
    </section>
  );
}
