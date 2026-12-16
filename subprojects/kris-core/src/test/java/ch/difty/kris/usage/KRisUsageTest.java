package ch.difty.kris.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import ch.difty.kris.KRis;
import ch.difty.kris.KRisException;
import ch.difty.kris.RisImportProblem;
import ch.difty.kris.RisImportResult;
import ch.difty.kris.domain.RisRecord;
import ch.difty.kris.domain.RisTag;
import ch.difty.kris.domain.RisType;
import io.reactivex.Observable;
import org.junit.jupiter.api.Test;

/**
 * Specification how to use {@link KRis} from Java
 */
class KRisUsageTest {

    //@formatter:off
    private final List<String> risLines = List.of(
        "TY  - JOUR",
        "AU  - Shannon, Claude E.",
        "PY  - 1948/07//",
        "TI  - A Mathematical Theory of Communication",
        "T2  - Bell System Technical Journal",
        "SP  - 379",
        "EP  - 423",
        "VL  - 27",
        "ER  - ",
        "TY  - JOUR",
        "TI  - Die Grundlage der allgemeinen Relativitätstheorie",
        "AU  - Einstein, Albert",
        "PY  - 1916",
        "SP  - 769",
        "EP  - 822",
        "JO  - Annalen der Physik",
        "VL  - 49",
        "ER  -"
    );
    //@formatter:on

    @Test
    void whenProcessingRisLinesAsList_willReturnListOfRisRecords() {
        final List<RisRecord> records = KRis.processList(risLines);
        assertThat(records).hasSize(2);
    }

    @Test
    void whenProcessingRisLinesAsObservable_willReturnObservableOfRisRecords() {
        final List<RisRecord> records = new ArrayList<>();

        final Observable<String> observable = Observable.fromIterable(risLines);

        KRis
            .processObservables(observable)
            .blockingSubscribe(records::add);

        assertThat(records).hasSize(2);
    }

    //@formatter:off
    private final List<String> risLinesWithProblem = List.of(
        "TY  - FOO",
        "TI  - A Mathematical Theory of Communication",
        "ER  - "
    );
    //@formatter:on

    @Test
    void whenProcessingRisLinesWithProblemsAsList_willReturnListOfRisImportResults() {
        final List<RisImportResult> results = KRis.processListWithProblems(risLinesWithProblem);

        assertThat(results).hasSize(1);
        final RisImportResult result = results.get(0);
        assertThat(result.getRecord().getTitle()).isEqualTo("A Mathematical Theory of Communication");
        assertThat(result.getProblems()).extracting(RisImportProblem::getRawValue).containsExactly("FOO");
    }

    @Test
    void whenProcessingRisLinesWithProblems_problemHasKindAndSeverity_resultHasLineNumbers() {
        final RisImportResult result = KRis.processListWithProblems(risLinesWithProblem).get(0);

        final RisImportProblem problem = result.getProblems().get(0);
        assertThat(problem.getKind()).isEqualTo(RisImportProblem.Kind.INVALID_VALUE);
        assertThat(problem.getSeverity()).isEqualTo(RisImportProblem.Severity.ERROR);
        assertThat(problem.getLineNumber()).isEqualTo(1);
        assertThat(result.getFirstLineNumber()).isEqualTo(1);
        assertThat(result.getLastLineNumber()).isEqualTo(3);
    }

    @Test
    void whenProcessingRisLinesWithProblemStrictly_exceptionProvidesProblem() {
        assertThatThrownBy(() -> KRis.processList(risLinesWithProblem))
            .isInstanceOfSatisfying(KRisException.class, e ->
                assertThat(e.getProblem().getKind()).isEqualTo(RisImportProblem.Kind.INVALID_VALUE));
    }

    @Test
    void whenProcessingRisLinesWithProblemStrictly_exceptionIsUncheckedAndCanBeCaughtAsRuntimeException() {
        try {
            KRis.processList(risLinesWithProblem);
            fail("expected KRisException");
        } catch (RuntimeException e) {
            assertThat(e).isInstanceOf(KRisException.class);
        }
    }

    @Test
    void tagValues_areReadOnly() {
        final Map<RisTag, Object> tagValues = KRis.processList(risLines).get(0).tagValues();

        assertThat(tagValues).containsEntry(RisTag.TY, RisType.JOUR);
        assertThatThrownBy(() -> tagValues.put(RisTag.AB, "x")).isInstanceOf(UnsupportedOperationException.class);
        @SuppressWarnings("unchecked") final List<String> authors = (List<String>) tagValues.get(RisTag.AU);
        assertThatThrownBy(() -> authors.add("x")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void whenProcessingRisLinesWithProblemsAsObservable_willReturnObservableOfRisImportResults() {
        final List<RisImportResult> results = new ArrayList<>();

        final Observable<String> observable = Observable.fromIterable(risLinesWithProblem);

        KRis
            .processObservablesWithProblems(observable)
            .blockingSubscribe(results::add);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getProblems()).extracting(RisImportProblem::getRawValue).containsExactly("FOO");
    }

    private final RisRecord risRecord = new RisRecord.Builder()
        .type(RisType.JOUR)
        .authors(Collections.singletonList("Shannon, Claude E."))
        .publicationYear("1948/07//")
        .title("A Mathematical Theory of Communication")
        .secondaryTitle("Bell System Technical Journal")
        .startPage("379")
        .endPage("423")
        .volumeNumber("27")
        .build();

    private final List<RisRecord> risRecords = Collections.singletonList(risRecord);

    private final int expectedLineCount = 9;

    @Test
    void whenProcessingRisRecordsAsList_willReturnListOfRisLines() {
        final List<String> lines = KRis.buildFromList(risRecords);
        assertThat(lines).hasSize(expectedLineCount);
    }

    @Test
    void whenProcessingRisRecordsAsObservable_willReturnObservableOfString() {
        final List<String> lines = new ArrayList<>();

        final Observable<RisRecord> observable = Observable.fromIterable(risRecords);

        KRis
            .exportObservable(observable)
            .blockingSubscribe(lines::add);

        assertThat(lines).hasSize(expectedLineCount);
    }
}
