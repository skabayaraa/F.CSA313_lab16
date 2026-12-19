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
 * ЭХЛЭЛИЙН 8 тест (регресс) + спецификациас (test-design.md) гаргасан EP/BVA тестүүд.
 *
 * <p>Хүлээгдэх утга бүрийг TicketPricing-ийн Javadoc спецификациас тооцсон.</p>
 */
class TicketPricingTest {

    private final TicketPricing tp = new TicketPricing();

    // ---------- Эхлэлийн 8 тест (регресс) ----------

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
        // Яг хэмжээг weekendSurchargeIsTwentyPercent шалгана.
        assertTrue(tp.finalPrice(30, true, 1) > tp.finalPrice(30, false, 1));
    }

    @Test
    @DisplayName("finalPrice: 10 хүний бүлэг, энгийн өдөр 8500")
    void groupDiscountWeekday() {
        assertEquals(8500, tp.finalPrice(30, false, 10));
    }

    // ---------- basePrice: EP + BVA (T1–T10) ----------

    @ParameterizedTest(name = "T: basePrice({0}) = {1}")
    @DisplayName("basePrice: ангиудын зааг утгууд (T2–T9)")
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

    @ParameterizedTest(name = "T: basePrice({0}) -> IllegalArgumentException")
    @DisplayName("basePrice: хүчингүй насны зааг (T1, T10)")
    @ValueSource(ints = {-1, 121})
    void basePriceRejectsInvalidAge(int age) {
        assertThrows(IllegalArgumentException.class, () -> tp.basePrice(age));
    }

    // ---------- finalPrice: EP + BVA (T11–T23) ----------

    @ParameterizedTest(name = "T: finalPrice({0}, {1}, {2}) = {3}")
    @DisplayName("finalPrice: бүлгийн хэмжээний зааг (T12–T14)")
    @CsvSource({
        "30, false, 1, 10000",
        "30, false, 9, 10000",
        "30, false, 10, 8500"
    })
    void finalPriceGroupSizeBoundaries(int age, boolean weekend, int groupSize, int expected) {
        assertEquals(expected, tp.finalPrice(age, weekend, groupSize));
    }

    @ParameterizedTest(name = "T: finalPrice({0}, true, 1) = {1}")
    @DisplayName("finalPrice: амралтын өдөр яг 20% нэмэгдэл (T15–T18)")
    @CsvSource({
        "30, 12000",
        "12, 6000",
        "70, 4800",
        "3, 0"
    })
    void weekendSurchargeIsTwentyPercent(int age, int expected) {
        assertEquals(expected, tp.finalPrice(age, true, 1));
    }

    @ParameterizedTest(name = "T: finalPrice({0}, {1}, {2}) = {3}")
    @DisplayName("finalPrice: нэмэгдлийн ДАРАА бүлгийн 15% хөнгөлөлт (T19–T21)")
    @CsvSource({
        "30, true, 10, 10200",
        "12, true, 10, 5100",
        "70, false, 10, 3400"
    })
    void groupDiscountAppliedAfterSurcharge(int age, boolean weekend, int groupSize, int expected) {
        assertEquals(expected, tp.finalPrice(age, weekend, groupSize));
    }

    @ParameterizedTest(name = "T: finalPrice({0}, {1}, {2}) -> IllegalArgumentException")
    @DisplayName("finalPrice: хүчингүй оролт (T11, T22, T23 + сөрөг groupSize)")
    @CsvSource({
        "30, false, 0",
        "30, false, -5",
        "-1, false, 1",
        "121, true, 10"
    })
    void finalPriceRejectsInvalidInput(int age, boolean weekend, int groupSize) {
        assertThrows(IllegalArgumentException.class, () -> tp.finalPrice(age, weekend, groupSize));
    }

    // ---------- Шинж чанарын (property-based) шалгалт: бүх хүчинтэй оролтоор ----------

    @Test
    @DisplayName("finalPrice: үнэ хэзээ ч сөрөг биш, амралтын өдөр хямд биш, бүлэг үнэтэй биш")
    void finalPricePropertiesHoldForAllValidInputs() {
        for (int age = 0; age <= 120; age++) {
            for (int groupSize = 1; groupSize <= 20; groupSize++) {
                int weekday = tp.finalPrice(age, false, groupSize);
                int weekend = tp.finalPrice(age, true, groupSize);
                int single = tp.finalPrice(age, false, 1);
                assertTrue(weekday >= 0, "сөрөг үнэ: age=" + age + ", group=" + groupSize);
                assertTrue(weekend >= weekday, "амралтын өдөр хямд: age=" + age + ", group=" + groupSize);
                assertTrue(weekday <= single, "бүлгийн үнэ ганцаарчилсанаас их: age=" + age + ", group=" + groupSize);
            }
        }
    }
}
