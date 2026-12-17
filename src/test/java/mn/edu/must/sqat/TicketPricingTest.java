package mn.edu.must.sqat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * ЭХЛЭЛИЙН тестүүд — ангиудын ДУНДААС авсан "аюулгүй" утгууд.
 *
 * <p>Эдгээр бүгд ногоон. Гэхдээ Лаб 9, 11-ийн сургамжийг сана:
 * хамралт өндөр, тест ногоон байлаа гээд код зөв гэсэн үг БИШ.
 * Таны ажил: спецификациас ЗААГ утгын тестүүд нэмж зөрүүг илрүүлэх.</p>
 */
class TicketPricingTest {

    private final TicketPricing tp = new TicketPricing();

    @Test
    @DisplayName("basePrice: багачууд (3 нас) үнэгүй")
    void toddlerFree() {
        assertEquals(0, tp.basePrice(3));
    }

    @Test
    @DisplayName("basePrice: хүүхэд (12 нас) 5000")
    void childPrice() {
        assertEquals(5000, tp.basePrice(12));
    }

    @Test
    @DisplayName("basePrice: том хүн (30 нас) 10000")
    void adultPrice() {
        assertEquals(10000, tp.basePrice(30));
    }

    @Test
    @DisplayName("basePrice: ахмад (70 нас) 4000")
    void seniorPrice() {
        assertEquals(4000, tp.basePrice(70));
    }

    @Test
    @DisplayName("basePrice: сөрөг нас exception")
    void negativeAgeThrows() {
        assertThrows(IllegalArgumentException.class, () -> tp.basePrice(-1));
    }

    @Test
    @DisplayName("finalPrice: groupSize 0 exception")
    void zeroGroupThrows() {
        assertThrows(IllegalArgumentException.class, () -> tp.finalPrice(30, false, 0));
    }

    @Test
    @DisplayName("finalPrice: амралтын өдөр үнэ нэмэгддэг (СУЛ тест!)")
    void weekendCostsMore() {
        // Лаб 11-ийн 'сул assert'-ын жишээ: чиглэлийг л шалгаж байна, ХЭМЖЭЭГ биш.
        // Спецификаци яг хэд гэж хэлж байгааг тестээр шалгах нь ТАНЫ даалгавар.
        assertTrue(tp.finalPrice(30, true, 1) > tp.finalPrice(30, false, 1));
    }

    @Test
    @DisplayName("finalPrice: 10 хүний бүлэг, энгийн өдөр 8500")
    void groupDiscountWeekday() {
        assertEquals(8500, tp.finalPrice(30, false, 10));
    }

    // ------------------------------------------------------------------
    // Спецификациас (test-design.md) гаргасан зааг утгын тестүүд
    // ------------------------------------------------------------------

    @ParameterizedTest(name = "basePrice({0}) = {1}")
    @DisplayName("basePrice: ангиудын зааг утгууд (T2-T9)")
    @CsvSource({
        "0, 0",
        "5, 0",
        "6, 5000",
        "17, 5000",
        "18, 10000",
        "64, 10000",
        "65, 4000",
        "120, 4000"
    })
    void basePriceAtBoundaries(int age, int expected) {
        assertEquals(expected, tp.basePrice(age));
    }

    @ParameterizedTest(name = "basePrice({0}) -> IllegalArgumentException")
    @DisplayName("basePrice: хүчингүй насны зааг (T1, T10)")
    @ValueSource(ints = {-1, 121})
    void basePriceRejectsOutOfRangeAge(int age) {
        assertThrows(IllegalArgumentException.class, () -> tp.basePrice(age));
    }

    @ParameterizedTest(name = "finalPrice({0}, weekend={1}, group={2}) = {3}")
    @DisplayName("finalPrice: weekend 20% нэмэгдэл ба бүлгийн 15% хөнгөлөлт (T11-T19, T23, T24)")
    @CsvSource({
        "30, true, 1, 12000",
        "12, true, 1, 6000",
        "70, true, 1, 4800",
        "3, true, 1, 0",
        "5, true, 1, 0",
        "6, true, 1, 6000",
        "30, false, 1, 10000",
        "30, false, 9, 10000",
        "30, false, 10, 8500",
        "30, true, 10, 10200",
        "70, true, 10, 4080",
        "65, false, 1, 4000",
        "6, true, 10, 5100"
    })
    void finalPriceMatchesSpec(int age, boolean weekend, int groupSize, int expected) {
        assertEquals(expected, tp.finalPrice(age, weekend, groupSize));
    }

    @ParameterizedTest(name = "finalPrice(30, false, {0}) -> IllegalArgumentException")
    @DisplayName("finalPrice: хүчингүй бүлгийн хэмжээ (T20, T21)")
    @ValueSource(ints = {0, -1})
    void finalPriceRejectsInvalidGroupSize(int groupSize) {
        assertThrows(IllegalArgumentException.class, () -> tp.finalPrice(30, false, groupSize));
    }

    @Test
    @DisplayName("finalPrice: шинж чанар — бүх хүчинтэй оролт дээр спекийн томьёо ба инвариантууд")
    void finalPricePropertiesHoldForAllValidInputs() {
        for (int age = 0; age <= 120; age++) {
            int base = tp.basePrice(age);
            for (int groupSize = 1; groupSize <= 20; groupSize++) {
                int weekday = tp.finalPrice(age, false, groupSize);
                int weekend = tp.finalPrice(age, true, groupSize);
                int expectedWeekday = groupSize >= 10 ? base * 85 / 100 : base;
                int surcharged = base * 120 / 100;
                int expectedWeekend = groupSize >= 10 ? surcharged * 85 / 100 : surcharged;
                String at = "age=" + age + ", groupSize=" + groupSize;
                assertEquals(expectedWeekday, weekday, at);
                assertEquals(expectedWeekend, weekend, at);
                assertTrue(weekday >= 0 && weekday <= weekend, "сөрөг биш, weekend >= weekday: " + at);
                assertTrue(weekday <= base, "бүлгийн үнэ суурь үнээс их биш: " + at);
            }
        }
    }

    @Test
    @DisplayName("finalPrice: хүчингүй нас basePrice-аас дамжина (T22)")
    void finalPriceRejectsInvalidAge() {
        assertThrows(IllegalArgumentException.class, () -> tp.finalPrice(121, false, 1));
    }
}
