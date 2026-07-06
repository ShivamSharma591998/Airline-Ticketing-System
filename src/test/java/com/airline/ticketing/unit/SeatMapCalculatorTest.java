package com.airline.ticketing.unit;

import com.airline.ticketing.domain.Aircraft;
import com.airline.ticketing.service.SeatMapCalculator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SeatMapCalculatorTest {

    @Test
    void generatesSeatsInRowMajorOrder() {
        Aircraft aircraft = new Aircraft("TestJet", 2, "ABC");

        List<String> seats = SeatMapCalculator.allSeats(aircraft);

        assertThat(seats).containsExactly("1A", "1B", "1C", "2A", "2B", "2C");
    }

    @Test
    void capacityIsRowsTimesColumns() {
        Aircraft aircraft = new Aircraft("Airbus A320-200", 30, "ABCDEF");

        assertThat(aircraft.getCapacity()).isEqualTo(180);
        assertThat(SeatMapCalculator.allSeats(aircraft)).hasSize(180);
    }

    @Test
    void validSeatLabelsAllowMembershipChecks() {
        Aircraft aircraft = new Aircraft("Boeing 777-300ER", 40, "ABCDEFGHJK");

        Set<String> valid = SeatMapCalculator.validSeatLabels(aircraft);

        assertThat(valid).contains("1A", "40K");
        assertThat(valid).doesNotContain("1I", "41A", "1L");
    }
}
