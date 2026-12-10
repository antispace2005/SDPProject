package awesometeam.loanstrategy;

import awesometeam.domain.ItemType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BorrowingStrategyTest {
    @ParameterizedTest
    @MethodSource("strategies")
    void appliesLoanLimitsAndDurations(BorrowingStrategy strategy, int maxLoans, int loanDays) {
        assertEquals(maxLoans, strategy.getMaxLoans());
        assertEquals(loanDays, strategy.getLoanDays());
        assertTrue(strategy.canBorrow(0, ItemType.BOOK));
        assertTrue(strategy.canBorrow(0, ItemType.MAGAZINE));
        assertTrue(strategy.canBorrow(maxLoans - 1, ItemType.BOOK));
        assertFalse(strategy.canBorrow(maxLoans, ItemType.BOOK));
        assertFalse(strategy.canBorrow(maxLoans, ItemType.MAGAZINE));
        assertFalse(strategy.canBorrow(maxLoans + 1, ItemType.BOOK));
        assertFalse(strategy.canBorrow(-1, ItemType.BOOK));
        assertFalse(strategy.canBorrow(0, null));
    }

    private static Stream<Arguments> strategies() {
        return Stream.of(
                Arguments.of(new RegularStrategy(), 3, 14),
                Arguments.of(new PremiumStrategy(), 5, 21),
                Arguments.of(new TeachingAssistantStrategy(), 10, 30)
        );
    }
}
