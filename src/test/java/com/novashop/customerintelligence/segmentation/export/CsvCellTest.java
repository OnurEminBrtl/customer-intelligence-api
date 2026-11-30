package com.novashop.customerintelligence.segmentation.export;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CsvCellTest {
    @Test
    void quotesSeparatorsQuotesAndLineBreaksWithoutCreatingExtraCells() {
        assertThat(CsvCell.encode("a,b;\"c\"\r\nd")).isEqualTo("\"a,b;\"\"c\"\"\r\nd\"");
        assertThat(CsvCell.encode(null)).isEqualTo("\"\"");
        assertThat(CsvCell.encode("30.30")).isEqualTo("\"30.30\"");
    }

    @ParameterizedTest
    @ValueSource(strings = {"=1+1", "+1", "-1", "@SUM(1)", "  =1+1", "\t=1+1", "\r=1+1", "\n=1+1", "＝1+1", "＋1", "－1", "＠SUM(1)"})
    void neutralizesFormulaIntroducersInsideTheQuotedCell(String input) {
        assertThat(CsvCell.encode(input)).startsWith("\"'").endsWith("\"");
    }
}
