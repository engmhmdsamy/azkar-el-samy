Data files the app reads from this folder. They are not included in this
repository; see the "Bundled data" section of ../README.md for sources.

Amiri.ttf   Arabic font, Amiri by Khaled Hosny, SIL Open Font License 1.1.
quran.txt   Quran text. One line per surah: number<TAB>name<TAB>ayahs joined by "|".
pages.txt   604 mushaf pages. One line per page: page<TAB>first surah<TAB>tokens.
hisn.json   Hisn al-Muslim chapters. Array of {"c": chapter, "a": [[text, count], ...]}.

Without them the app still builds and runs; the adhkar library and the mushaf
just come up empty.
