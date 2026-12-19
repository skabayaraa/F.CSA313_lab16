# Лаб 16 — Эцсийн нэгтгэсэн даалгавар

F.CSA313 Программ хангамжийн чанарын баталгаа ба тест (2026 намар)

**Оюутны код ба нэр:** B232270145, Э.Энхсаруул · GitHub: [`skabayaraa`](https://github.com/skabayaraa) · Хэлбэр: ганцаарчилсан (self-review)

### Орчин (`results/versions.txt`)

```text
openjdk version "17.0.21.1" 2026-11-17
OpenJDK Runtime Environment (build 17.0.21.1+2-1-24.04.1-Ubuntu)
OpenJDK 64-Bit Server VM (build 17.0.21.1+2-1-24.04.1-Ubuntu, mixed mode, sharing)
Apache Maven 3.9.11 (3e54c93a704957b63ee3494413a2b544fd3d825b)
Maven home: /opt/maven
Java version: 17.0.21.1, vendor: Ubuntu, runtime: /usr/lib/jvm/java-17-openjdk-amd64
Default locale: en, platform encoding: UTF-8
OS name: "linux", version: "6.18.44-fc-v3140", arch: "amd64", family: "unix"
```

Кино театрын тасалбарын үнийн логик (`TicketPricing`) — спецификацитай, хэрэгжүүлэлтэд нь алдаа нуугдсан байсан.
Урсгал: тест дизайн → хамгаалагдсан `main` → PR #1 (тест → улаан → алдаа засвар → ногоон) → PR #2 (PIT mutation score) → энэ тайлан (PR #3).

## Командууд

```bash
mvn -B clean verify                                          # 3 хаалга: Checkstyle + тест + хамралт (80%)
mvn -B test-compile org.pitest:pitest-maven:mutationCoverage # тайлан: target/pit-reports/index.html
```

---

# Тайлан

## 1. Тест дизайн (кодоос өмнө)

Бөглөсөн хүснэгтүүд: **[`test-design.md`](test-design.md)** — basePrice-д 6 EP анги (E1–E6), weekend/groupSize-д 6 нэмэлт анги (F1–F6), хослолын хүлээгдэх үнийн хүснэгт, 9 BVA зааг (-1/0, 5/6, 17/18, 64/65, 120/121, бүлэг 0/1 ба 9/10, weekend, дараалал), 23 мөр бүхий тестийн төлөвлөгөө (T1–T23). Хүлээгдэх үр дүн бүрийг зөвхөн Javadoc спецификациас тооцсон.

Дизайн тестээс өмнө байсны нотолгоо: PR #1-ийн **эхний** commit `c301648 docs: fill in EP/BVA test design from the spec (before writing tests)` нь зөвхөн `test-design.md`-г өөрчилсөн, тестүүд дараагийн `86d3365` commit-д орсон.

## 2. Хамгаалагдсан main

`protect-main` ruleset (Target: default branch `main`, Enforcement: Active, Bypass list хоосон): Require a pull request before merging (Required approvals = 0, ганцаарчилсан ажил), Require status checks to pass → `build` (+ Require branches to be up to date), Block force pushes, Restrict deletions.

`main` руу шууд push хийхэд татгалзсан (`results/direct-push-rejected.txt`):

```text
remote: error: GH013: Repository rule violations found for refs/heads/main.
remote: - Changes must be made through a pull request.
remote: - Required status check "build" is expected.
 ! [remote rejected] main -> main (push declined due to repository rule violations)
```

## 3. PR #1 — тестүүд алдааг илчилж, засагдсан

PR #1: https://github.com/skabayaraa/F.CSA313_lab16/pull/1

Спецификацийн тестүүдийг нэмэхэд **31 тестээс 7 нь улаан** болсон (`results/mvn-test-red.txt`: `Tests run: 31, Failures: 7`). 7 унасан тест нь кодын **3 өөр байрлалын** алдаанаас үүдэлтэй:

| Алдаа № | Мөр/код (starter) | Спецификаци юу гэдэг | Тест яаж барив (`results/mvn-test-red.txt`) | Төрөл |
|---------|-------------------|----------------------|---------------------------------------------|-------|
| 1 | мөр 36: `if (age <= 6) { return 0; }` | 0–5 нас үнэгүй, 6 настай бол хүүхэд (5000) | `basePriceAtBoundaries` (T4, `basePrice(6)`): `expected: <5000> but was: <0>` | Зааг (off-by-one, 5/6) |
| 2 | мөр 42: `if (age > 65) { return 4000; }` | 65–120 нас ахмад (4000) — 65 орно | `basePriceAtBoundaries` (T8, `basePrice(65)`): `expected: <4000> but was: <10000>` | Зааг (`>` ба `>=`, 64/65) |
| 3 | мөр 55: `price = price + price / 20;` | Амралтын өдөр суурь үнэ дээр **20%** нэмэгдэл | `weekendSurchargeIsTwentyPercent` (T15–T17): `expected: <12000> but was: <10500>`, `<6000>`/`<5250>`, `<4800>`/`<4200>`; `groupDiscountAppliedAfterSurcharge` (T19, T20): `expected: <10200> but was: <8925>`, `<5100>`/`<4462>` | Тогтмол (5% биш 20%) |

Алдаа №3 нь 5 тестийг нэг дор унагасан — унасан тестийн тоо (7) ≠ алдааны тоо (3). Starter-ийн сул `weekendCostsMore` тест (`>`-ийг л шалгадаг) энэ алдааг огт барьж чадаагүй.

Засвар: алдаа бүрийг **тусдаа commit**-оор, **зөвхөн `src/main`**-ийг өөрчилж зассан. PR-ын Checks-д улаанаас ногоон болсон түүх:

| Commit | Өөрчилсөн файл | CI (`build`) |
|--------|----------------|--------------|
| `86d3365 test: add EP/BVA spec tests (7 fail -> bugs found)` | тест + `results/mvn-test-red.txt` | ❌ failure |
| `34f6316 fix: bug #1 - toddlers are free only up to age 5 (age 6 is a child)` | `TicketPricing.java` | ❌ failure |
| `d308083 fix: bug #2 - senior price starts at age 65 (inclusive)` | `TicketPricing.java` | ❌ failure |
| `30382bf fix: bug #3 - weekend surcharge is 20% (price / 5), not 5%` | `TicketPricing.java` | ✅ success |

Засварын дараа `results/mvn-verify-fixed.txt`: `Tests run: 32, Failures: 0` (review-ээс нэмэгдсэн сөрөг groupSize тестийн хамт), `All coverage checks have been met`, `BUILD SUCCESS`.

### Self-review (PR #1, `review-checklist.md`)

| Олдвор (мөрөн дээр) | Checklist-ийн чиглэл | Шийдвэр |
|---------------------|----------------------|---------|
| `price / 5` бүхэл хуваалт — таслалтыг тайлбарлах уу? (`TicketPricing.java`) | 1. Зөв байдал | Зассан — кодонд тайлбар нэмэв (`f9ae2b1`) |
| `85 / 100`, `5000` г.м. "шидэт тоо" (`TicketPricing.java`) | 3. Уншигдах байдал | Няцаасан — алдаа засварын PR-ыг хамгийн бага өөрчлөлттэй байлгав, refactor тусдаа |
| `weekendCostsMore` сул assert (`TicketPricingTest.java`) | 2. Тестүүд | Хадгалсан — регресс тест; `weekendSurchargeIsTwentyPercent` нөхнө |
| groupSize-д зөвхөн 0 (зааг) шалгасан (`TicketPricingTest.java`) | 2. Тестүүд / 1. Зөв байдал | Зассан — `finalPrice(30, false, -5)` нэмэв (`54fbbda`) |

## 4. PR #2 — mutation score (PIT)

PR #2: https://github.com/skabayaraa/F.CSA313_lab16/pull/2

| Хэмжилт | Файл | Мөрийн хамралт | Mutation score |
|---------|------|----------------|----------------|
| Starter (8 тест) | `results/pit-start.txt` | 18/18 (100%) | **Generated 31 mutations Killed 23 (74%)** |
| Өмнө — PR #1-ийн тестүүдийн дараа | `results/pit-before.txt` | 18/18 (100%) | **Generated 31 mutations Killed 31 (100%)** |
| Дараа — PR #2-ын тестийн дараа | `results/pit-after.txt` | 18/18 (100%) | **Generated 31 mutations Killed 31 (100%)** |

Starter дээр мөрийн хамралт 100% байхад 8 мутант амьд үлдсэн. PR #1-ийн зааг тестүүд эдгээрийг бүгдийг алсан (мөрийн дугаар нь `pit-start`-ийн тайлангийнх):

| Амьд байсан мутант (starter) | Яагаад амьд үлдсэн | Алсан тест (PR #1) |
|------------------------------|--------------------|--------------------|
| мөр 33: `age < 0` → `age <= 0` (changed conditional boundary) | 0 нас тестлэгдээгүй | `basePriceAtBoundaries` — `basePrice(0) = 0` |
| мөр 33: `age > 120` → `age >= 120` (changed conditional boundary) | 120 нас тестлэгдээгүй | `basePriceAtBoundaries` — `basePrice(120) = 4000` |
| мөр 33: `age > 120` шалгалтыг үргэлж худал болгох (removed conditional) | 121 нас тестлэгдээгүй | `basePriceRejectsInvalidAge(121)`, `finalPriceRejectsInvalidInput(121, true, 10)` |
| мөр 36: `age <= 6` → `age < 6` | 5/6 зааг тестлэгдээгүй | `basePriceAtBoundaries` — `basePrice(5) = 0` |
| мөр 39: `age <= 17` → `age < 17` | 17/18 зааг тестлэгдээгүй | `basePriceAtBoundaries` — `basePrice(17) = 5000` |
| мөр 42: `age > 65` → `age >= 65` | 64/65 зааг тестлэгдээгүй | `basePriceAtBoundaries` — `basePrice(65) = 4000` |
| мөр 55: `price / 20` → `price * 20` | `weekendCostsMore` зөвхөн `>`-ийг шалгадаг (сул assert) | `weekendSurchargeIsTwentyPercent` — яг 12000/6000/4800/0 |
| мөр 57: `groupSize >= 10` нөхцөлийг үргэлж үнэн болгох | 1–9 хүний бүлэг тестлэгдээгүй | `finalPriceGroupSizeBoundaries` — `finalPrice(30, false, 1) = 10000` |

**Яагаад PR #2-т алах амьд мутант үлдээгүй вэ?** `pit-before` аль хэдийн 31/31 (100%) байсан: PR #1-ийн BVA тестүүд яг эдгээр ангийн ирмэгүүд дээр бичигдсэн тул зааг солих мутант бүр ядаж нэг тестийг унагадаг. Лабын заавар энэ тохиолдлыг зөвшөөрдөг ("PR #1-ийн зааг тестүүд сайн бол 100% гарч болно"). PR #2-т нэмэлтээр бүх хүчинтэй оролтоор (нас 0–120 × бүлэг 1–20 × weekend) шинж чанар шалгах тест `finalPricePropertiesHoldForAllValidInputs` нэмсэн — "үнэ хэзээ ч сөрөг биш", "амралтын өдөр хямд биш", "бүлгийн үнэ ганцаарчилсанаас их биш" (нэмэлт даалгавар б). Score 100%-иас өсөх боломжгүй тул `pit-after` ч 31/31 хэвээр; энэ тест ирээдүйн рефакторд (жишээ нь хөнгөлөлтийн дарааллыг андуурах) хамгаалалт болно.

## 5. Commit түүх (ажлын урсгал)

PR-уудыг **merge commit**-оор нэгтгэсэн тул `main`-ий түүхэнд алхам бүр харагдана (`git log --graph --oneline`):

```text
*   Merge pull request #2 from skabayaraa/feature/mutation
|\
| * docs: add PIT after (31 mutations, 31 killed, 100%)
| * test: add property checks for finalPrice over all valid inputs (optional task b)
| * docs: add PIT before (after PR #1 tests: 31 mutations, 31 killed, 100%)
| * docs: add PIT baseline of the starter code (pit-start: 31 mutations, 23 killed, 74%)
|/
*   Merge pull request #1 from skabayaraa/feature/spec-tests
|\
| * docs: refresh green verify log after review changes
| * test: also reject a negative group size (review)
| * docs: explain integer rounding of the weekend surcharge (review)
| * docs: add log of rejected direct push to main
| * docs: add green verify log after the bug fixes
| * fix: bug #3 - weekend surcharge is 20% (price / 5), not 5%            ✅
| * fix: bug #2 - senior price starts at age 65 (inclusive)               ❌
| * fix: bug #1 - toddlers are free only up to age 5 (age 6 is a child)  ❌
| * test: add EP/BVA spec tests (7 fail -> bugs found)                    ❌
| * docs: fill in EP/BVA test design from the spec (before writing tests)
|/
* chore: starter with hidden bugs
```

`results/pit-start.txt` нь starter commit-ийн (`e77e9f8`) код дээр ажиллуулсан гаралт бөгөөд `main` хамгаалагдсан тул PR #2-оор орсон.

## 6. Дүгнэлт

Зааг утгын шинжилгээ (BVA) гурван алдааны хоёрыг шууд барив: 5/6 болон 64/65 заагийн тест бүр нэг off-by-one алдааг (`<= 6`, `> 65`) ил гаргасан. Гурав дахь алдааг (5% нэмэгдэл) хүлээгдэх үр дүнг спецификациас яг тооцсон EP тест барьсан — зөвхөн "үнэ нэмэгдсэн эсэх"-ийг шалгадаг сул assert үүнийг хэзээ ч олохгүй. Starter-ийн 8 "ногоон" тест юу ч олоогүй шалтгаан нь бүгд ангийн ДУНДААС (3, 12, 30, 70 нас) утга авсан явдал: алдаанууд зөвхөн ангийн ирмэг дээр илэрдэг тул дунд утга аль ч хувилбарт ижил хариу өгдөг. Тэр үед мөрийн хамралт 100% байсан ч mutation score 74% байсан нь хамралт зөвхөн "мөр ажилласан эсэх"-ийг, mutation score харин "тест тухайн мөрийн буруу хувилбарыг ялгаж чадах эсэх"-ийг хэмждэгийг харуулсан. PIT-ийн амьд үлдсэн 8 мутантын 5 нь яг зааг солих (changed conditional boundary) мутант, 1 нь 121 насны хүчингүй заагтай холбоотой байсан нь BVA тест хаана дутуу байгааг заасан бодит газрын зураг болсон. Спецификациас тест бичиж CI-г зориуд улаан болгоод, алдаа бүрийг тусдаа commit-оор засах нь алдаа бүр ямар тестээр баригдаж, ямар засвараар арилсныг git түүх болон PR-ын Checks дээр нотлох боломж олгосон. Бодит ажилд энэ урсгалыг ингэж хэрэглэнэ: шинэ функц бүрт эхлээд спецификациас EP/BVA хүснэгт гаргаж, тестийг кодоос өмнө бичиж, хамгаалагдсан `main` дээр зөвхөн ногоон CI-тай PR-ыг нэгтгэнэ. Мөн хамралтын хаалга дээр нэмээд mutation score-ийг тогтмол хэмжиж, амьд мутант бүрийг "тестийн сохор цэг" гэж үзэн засах нь регрессийг эрт барих хамгийн хямд арга юм.
