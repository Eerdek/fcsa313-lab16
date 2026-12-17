# Лаборатори №16 — Эцсийн нэгтгэсэн даалгавар (TicketPricing)

**Оюутан:** Эрдэнэбаяр
**Оюутны код:** B232270136
**Хичээл:** F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)
**Хэлбэр:** Ганцаарчилсан. Review нь self-review хэлбэрээр хийгдсэн.

`results/versions.txt`:

```
openjdk version "17.0.20.1" 2026-08-18
OpenJDK Runtime Environment Temurin-17.0.20.1+1 (build 17.0.20.1+1)
OpenJDK 64-Bit Server VM Temurin-17.0.20.1+1 (build 17.0.20.1+1, mixed mode, sharing)
Apache Maven 3.9.9 (8e8579a9e76f7d015ee5ec7bfcdc97d260186937)
Maven home: C:\Users\THE_FEDzUP\tools\apache-maven-3.9.9
Java version: 17.0.20.1, vendor: Eclipse Adoptium, runtime: C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot
Default locale: en_US, platform encoding: Cp1252
OS name: "windows 11", version: "10.0", arch: "amd64", family: "windows"
```

**Орчны тэмдэглэл:**
- Заавар Ubuntu-д зориулагдсан. Энэ ажлыг Windows 11 + Temurin JDK 17 + Maven 3.9.9 дээр хийв.
- Хавтасны зам кирилл үсэгтэй тул JaCoCo/PIT-ийн agent зам эвдэрдэг (Лаб 9–11-тэй ижил). Тиймээс ижил хавтас руу заасан ASCII junction-аас (`C:\THE_FEDzUP\lab16-final`) `mvn`-ийг ажиллуулав.
- Гаралтыг `tee`-ийн оронд `cmd /c "mvn -B verify > results\mvn-verify-fixed.txt 2>&1"` гэж хадгалсан.
- CI (GitHub Actions, Ubuntu) нь ижил `mvn -B verify`-г ажиллуулдаг.

| Холбоос | |
|---|---|
| Тест дизайн | [`test-design.md`](test-design.md) |
| PR #1 — тестүүд алдааг илчилж, засвар | https://github.com/Eerdek/fcsa313-lab16/pull/1 |
| PR #2 — mutation score | https://github.com/Eerdek/fcsa313-lab16/pull/2 |
| PR #3 — энэ тайлан | `docs/report` branch-ийн PR |

---

## 0. Эхлэлийн хэмжилт (starter)

| Хэмжилт | Утга | Файл |
|---|---|---|
| `mvn -B clean verify` | 0 Checkstyle зөрчил, **Tests run: 8**, Failures 0, BUILD SUCCESS | `results/mvn-verify-start.txt` |
| JaCoCo | LINE_MISSED **0**, LINE_COVERED 18, BRANCH_MISSED 1 / BRANCH_COVERED 15 | `results/jacoco-start.csv` |
| PIT | **Generated 31 mutations Killed 23 (74%)** | `results/pit-start.txt` |

Мөрийн хамралт 100% боловч код 3 алдаатай байсан (доор). Хамралт 100% нь сайн тест гэсэн үг биш.

## 1. Тест дизайн — кодоос ӨМНӨ

[`test-design.md`](test-design.md)-д:
- EP-ийн ангиуд (basePrice: E1–E6; finalPrice: F1–F5);
- BVA заагууд: -1/0, 5/6, 17/18, 64/65, 120/121, groupSize 0/1 ба 9/10, weekend false/true;
- 24 мөр бүхий тестийн төлөвлөгөө (T1–T24).

Хүлээгдэх утгыг **зөвхөн спекээс** тооцов. Жишээ нь том хүн weekend-д 10000 × 1.2 = 12000, бүлэгтэй бол 12000 × 0.85 = 10200.
Дизайн тестээс өмнө хийгдсэн нь `git log`-оос харагдана: `adaa5a4 docs: test design ...` commit нь `c503032 test: spec boundary tests ...`-ээс өмнө орсон.

## 2. Репо + хамгаалагдсан main

Ruleset `protect-main` (Settings → Rules → Rulesets), Target нь default branch (main), Enforcement: **Active**:
- Require a pull request before merging, Required approvals **0** (ганцаарчилсан ажил);
- Require status checks to pass: **`build`** (GitHub Actions), up to date байхыг шаардана;
- Block force pushes, Restrict deletions;
- Bypass list **хоосон**.

Шууд push хийхэд татгалзсан (`results/direct-push-rejected.txt`):

```
remote: error: GH013: Repository rule violations found for refs/heads/main.
remote: - Changes must be made through a pull request.
remote: - Required status check "build" is expected.
 ! [remote rejected] main -> main (push declined due to repository rule violations)
```

## 3. PR #1 — тестүүд алдааг илчилнэ

Дизайныг `@ParameterizedTest` + `@CsvSource`/`@ValueSource` ашиглан тест болгов. Эхлэлийн 8 тест регресс болгон хадгалагдсан.
`mvn -B test` → **Tests run: 32, Failures: 9**, BUILD FAILURE (`results/mvn-test-red.txt`). CI мөн улаан болсон.

### Алдааны хүснэгт

| Алдаа № | Мөр/код | Спецификаци юу гэдэг | Тест яаж барив (`results/mvn-test-red.txt`) | Төрөл |
|---|---|---|---|---|
| **#1** | L36 `if (age <= 6)` → 6 настай хүүхэд 0 төлдөг | 0–5 нас = 0, **6**–17 нас = 5000 | `basePriceAtBoundaries[3]` (age=6): `expected: <5000> but was: <0>`; `finalPriceMatchesSpec[11]` (6, true, 10): `expected: <5100> but was: <0>` | Зааг (off-by-one, `<=` утга буруу) |
| **#2** | L42 `if (age > 65)` → 65 настай хүн том хүний үнэ төлдөг | **65**–120 нас = 4000 | `basePriceAtBoundaries[7]` (age=65): `expected: <4000> but was: <10000>`; `finalPriceMatchesSpec[10]` (65, false, 1): `expected: <4000> but was: <10000>` | Зааг (`>` ба `>=` андуурсан) |
| **#3** | L55 `price = price + price / 20` → нэмэгдэл **5%** болсон | weekend үед суурь үнэ дээр **20%** нэмэгдэл | `finalPriceMatchesSpec[1]` (30, true, 1): `expected: <12000> but was: <10500>`; мөн [2] 6000/5250, [3] 4800/4200, [8] 10200/8925, [9] 4080/3570 | Тогтмол (буруу коэффициент) |

9 тест унасан ч алдаа **3**: #1 нь 2 тест, #2 нь 2 тест, #3 нь 5 тестийг унагаасан.

### Засвар (зөвхөн `src/main`, алдаа бүрд нэг commit)

| Commit | Өөрчлөлт | CI |
|---|---|---|
| `614fd0b fix(#1)` | `age <= 6` → `age <= 5` | ❌ (#2, #3 үлдсэн) |
| `ffc3660 fix(#2)` | `age > 65` → `age >= 65` | ❌ (#3 үлдсэн) |
| `a8187fb fix(#3)` | `price + price / 20` → `price * 120 / 100` | ✅ |

`mvn -B clean verify` → **Tests run: 32, Failures: 0**, 0 Checkstyle зөрчил, «All coverage checks have been met», BUILD SUCCESS (`results/mvn-verify-fixed.txt`).
PR #1-ийн Checks түүх: `c503032` улаан → `614fd0b` улаан → `ffc3660` улаан → `a8187fb` ногоон → `923da28` ногоон → `ed7259c` ногоон. Үүний дараа merge хийв.

### Self-review (PR #1 дээрх inline сэтгэгдлүүд)

| Олдвор (мөр) | Checklist-ийн чиглэл | Авторын хариу |
|---|---|---|
| `TicketPricing.java:55`: `price * 120 / 100` ба `price + price / 5` хоёр 5-д хуваагдахгүй үнэ дээр ижил тайралт өгөх үү? | 1. Зөв байдал | **Няцаав.** p бүхэл тоо тул хоёр илэрхийлэл хоёулаа floor(1.2p) болж ижил (p = 4999 үед хоёулаа 5998). Overflow-ын эрсдэл ч алга. |
| `TicketPricing.java:58`: 120/100, 85/100 болон насны заагууд magic number байна | 3. Уншигдах байдал | **Хойшлуулав.** Энэ PR-ын засварын commit бүр нэг алдаа засах, зөвхөн src/main-ийг өөрчлөх ёстой. Refactor холих нь diff-ийг томруулна. |
| `TicketPricingTest.java:107`: `3, true, 1, 0` нь дунд утга, weekend-тэй хамт 5/6 заагийг шалгахгүй | 2. Тестүүд | **Засав** (`ed7259c`): `5, true, 1, 0` ба `6, true, 1, 6000` мөрүүдийг нэмэв. |

## 4. PR #2 — mutation score (PIT, `STRONGER` операторууд)

| Хэмжилт | Generated | Killed | Score | Файл |
|---|---|---|---|---|
| Starter (8 тест, алдаатай код) | 31 | 23 | **74%** | `results/pit-start.txt` |
| **Өмнө** (PR #1-ийн дараа) | 31 | 31 | **100%** | `results/pit-before.txt` |
| Хайгуул: `-Dmutators=ALL` | 57 | 57 | 100% | `results/pit-explore-all.txt` |
| **Дараа** (PR #2, шинж чанарын тест нэмсэн) | 31 | 31 | **100%** | `results/pit-after.txt` |

**PR #2-т амьд мутант алаагүй шалтгаан:** PR #1-ийн дараа амьд мутант **0** болсон. Хамгийн өргөн `ALL` багцаар 57 мутант үүсгэхэд ч бүгд үхсэн. Starter үед амьд үлдсэн 8 мутантын жагсаалтыг (`results/pit-start-mutations.xml`, PIT-ийн өөрийн XML тайлан, starter commit `2caa5c7` дээр ажиллуулсан) PR #1-ийн аль тест алсныг доор харуулав:

| Starter-ийн амьд мутант | Одоо алдаг тест |
|---|---|
| L33 `age < 0` → `age <= 0` (changed conditional boundary) | `basePriceAtBoundaries` (0 → 0) |
| L33 `age > 120` → `age >= 120` (changed conditional boundary) | `basePriceAtBoundaries` (120 → 4000) |
| L33 `age > 120` шалгалтыг false болгосон (removed conditional) | `basePriceRejectsOutOfRangeAge` (121 → exception) |
| L36 багачуудын заагийн boundary мутант | `basePriceAtBoundaries` (5 → 0, 6 → 5000) |
| L39 `age <= 17` → `age < 17` | `basePriceAtBoundaries` (17 → 5000) |
| L42 ахмадын заагийн boundary мутант | `basePriceAtBoundaries` (64 → 10000, 65 → 4000) |
| L55 `/` → `*` (Replaced integer division with multiplication) | `finalPriceMatchesSpec` (яг 12000 гэж шалгана) |
| L57 `groupSize >= 10` → `true` (removed conditional) | `finalPriceMatchesSpec` (30, false, 1/9 → 10000) |

Starter-ийн `weekendCostsMore` нь `assertTrue(weekend > weekday)` гэж зөвхөн **чиглэлийг** шалгадаг сул тест байв. Тиймээс `/20` → `*20` мутантыг ч, 5%-ийн алдааг ч барьж чадаагүй.
PR #2-т нэмсэн шинж чанарын тест (`finalPricePropertiesHoldForAllValidInputs`) нь 121 нас × 2 × 20 бүлэг = 4840 хослол дээр спекийн томьёо болон инвариантуудыг шалгана: сөрөг биш, weekend ≥ weekday, бүлгийн үнэ ≤ суурь.
`mvn -B clean verify` (PR #2) → Tests run: 35, BUILD SUCCESS (`results/mvn-verify-pr2.txt`).

## 5. Дүгнэлт

1. Гурван алдааг гурвууланг нь **спекээс гаргасан BVA зааг тестүүд** барив. #1 ба #2 нь яг 5/6 ба 64/65 заагийн хоёр талын утгаар, #3 нь weekend-ийн нэмэгдлийн **яг хэмжээг** (12000) шалгасан тестээр илэрсэн.
2. Starter-ийн 8 "ногоон" тест юу ч олоогүй, учир нь бүгд ангийн **дундаас** утга авсан (3, 12, 30, 70 нас). Алдаа нь зааг дээр амьдардаг.
3. Starter-ийн weekend тест `assertTrue(a > b)` гэж зөвхөн чиглэлийг шалгасан тул 5%-ийн нэмэгдлийг ч "зөв" гэж үзсэн. Энэ бол Лаб 11-ийн "сул assert"-ын бодит жишээ.
4. Хамралт ба mutation score-ын ялгаа тод харагдав: starter-ийн мөрийн хамралт **100%** байхад mutation score **74%** байсан. Хамралт мөр ажилласныг хэлдэг бол mutation score тест өөрчлөлтийг **барьж** чадах эсэхийг хэмждэг.
5. Starter-ийн амьд 8 мутантын 7 нь заагийн мутант байсан бөгөөд яг тэр байрлалд жинхэнэ алдаа нуугдаж байв. PIT-ийн амьд мутантуудыг харсан бол алдаа хаана байгааг шууд зааж өгөх байсан.
6. PR #1-ийн дараа score 100% болж, `ALL` операторын 57 мутант ч үхсэн. Тест дизайныг EP+BVA-аар системтэй хийвэл mutation score дагаад өсдөгийг харуулав.
7. "Тест түрүүлж, код дараа нь" урсгал Checks түүхэд улаан → улаан → улаан → ногоон гэж үлдсэн. Засвар бүр аль тестийг ногоон болгосныг commit бүрээр нь харж болно.
8. Branch protection нь main-д тестгүй, улаан CI-тай код орохыг техникийн хувьд хааж байна. Self-review нь CI барьж чадахгүй зүйлийг (тест дизайны цоорхой, нэршил/magic number) олсон.
9. Бодит ажилд энэ урсгалыг ингэж хэрэглэнэ: спекээс EP/BVA хүснэгт гаргах, тестийг кодын засвараас өмнө PR-д оруулах, CI-ийн гурван хаалга болон PIT-ийг тогтмол ажиллуулах, амьд мутантыг "тестийн сохор цэг"-ийн жагсаалт гэж үзэх.

## AI ашигласан тухай (ил тод мэдэгдэл)

Энэ лабыг AI туслах **Claude Code (Anthropic)**-ийн тусламжтайгаар гүйцэтгэв. Үүнд:
- test-design.md-ийн хүснэгт, JUnit тестүүд;
- алдааны шинжилгээ болон засвар;
- self-review сэтгэгдлүүд ба хариултууд;
- README-ийн бичвэр;
- git/gh/mvn тушаал ажиллуулах.

Бүх тоо (тестийн тоо, expected/but was мөр, PIT score) нь бодитоор ажиллуулсан `results/*` файлууд болон GitHub Actions-ийн Checks-ээс шууд авсан.
