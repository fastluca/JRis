package ch.difty.kris.guide;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import ch.difty.kris.KRis;
import ch.difty.kris.KRisException;
import ch.difty.kris.KRisIO;
import ch.difty.kris.RisImportProblem;
import ch.difty.kris.RisImportResult;
import ch.difty.kris.domain.RisRecord;
import ch.difty.kris.domain.RisType;
import io.reactivex.Observable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SuppressWarnings("ALL")
public class GuideExamples {

    //region export

    // tag::risRecords[]
    private final RisRecord record1 = new RisRecord.Builder()
        .type(RisType.JOUR)
        .authors(List.of("Shannon, Claude E."))
        .publicationYear("1948/07//")
        .title("A Mathematical Theory of Communication")
        .secondaryTitle("Bell System Technical Journal")
        .startPage("379")
        .endPage("423")
        .volumeNumber("27")
        .build();

    private final RisRecord record2 = new RisRecord.Builder()
        .type(RisType.JOUR)
        .authors(List.of("Turing, Alan Mathison"))
        .publicationYear("1948/07//")
        .periodicalNameFullFormatJO("Proc. of London Mathematical Society")
        .title("On computable numbers, with an application to the Entscheidungsproblem")
        .secondaryTitle("Bell System Technical Journal")
        .startPage("230")
        .endPage("265")
        .volumeNumber("47")
        .issue("1")
        .primaryDate("1937")
        .build();
    // end::risRecords[]

    void fromList() {
        // tag::fromList[]
        final List<RisRecord> records = List.of(record1, record2);

        List<String> lines = KRis.buildFromList(records);
        // end::fromList[]
        System.out.println(lines);
    }

    void fromListCustomSort() {
        // tag::fromListCustomSort[]
        final List<RisRecord> records = List.of(record1, record2);
        final List<String> sort = List.of("SP", "EP", "T1");

        List<String> lines = KRis.buildFromList(records, sort);
        // end::fromListCustomSort[]
        System.out.println(lines);
    }

    // tag::fromObservable[]
    void fromObservable() throws IOException {
        final List<RisRecord> records = List.of(record1, record2);
        final Observable<RisRecord> observable = Observable.fromIterable(records);

        final BufferedWriter writer = new BufferedWriter(new FileWriter("export.ris"));

        KRis
            .exportObservable(observable)
            .doFinally(() -> closeWriter(writer))
            .blockingSubscribe(writer::append);
    }

    private void closeWriter(final BufferedWriter writer) {
        try {
            writer.close();
        } catch (Exception ex) {
        }
    }
    // end::fromObservable[]

    void writerExport() throws IOException {
        // tag::writerExport[]
        final List<RisRecord> records = List.of(record1, record2);

        try (final BufferedWriter writer = new BufferedWriter(new FileWriter("export.ris"))) {
            KRisIO.export(records, writer);
        }
        // end::writerExport[]
    }

    void fileExport() {
        // tag::fileExport[]
        final List<RisRecord> records = List.of(record1, record2);

        final File file = new File("export.ris");

        KRisIO.export(records, file);
        // end::fileExport[]
    }

    void streamExport() throws IOException {
        // tag::streamExport[]
        final List<RisRecord> records = List.of(record1, record2);

        try (OutputStream s = new BufferedOutputStream(new FileOutputStream("export.ris"))) {
            KRisIO.export(records, s);
        }
        // end::streamExport[]
    }

    void pathExport() {
        // tag::pathExport[]
        final List<RisRecord> records = List.of(record1, record2);

        KRisIO.export(records, "export.ris");
        // end::pathExport[]
    }

    //endregion

    //region import
    void process() throws IOException {
        // tag::process[]
        final List<RisRecord> fromFile = KRisIO.process(new File("import.ris"));
        final List<RisRecord> fromPath = KRisIO.process("import.ris");
        // reader and input stream belong to the caller, KRis does not close them
        try (final BufferedReader reader = new BufferedReader(new FileReader("import.ris"))) {
            final List<RisRecord> fromReader = KRisIO.process(reader);
        }
        try (final InputStream s = new BufferedInputStream(new FileInputStream("import.ris"))) {
            final List<RisRecord> fromInputStream = KRisIO.process(s);
        }
        // end::process[]
    }

    void processCatchingKRisException() throws IOException {
        // tag::processCatchingKRisException[]
        try {
            KRisIO.process("import.ris");
        } catch (KRisException e) {
            final RisImportProblem problem = e.getProblem();
            System.out.println(problem.getKind() + " in line " + problem.getLineNumber() + ": " + problem.getRawValue());
        }
        // end::processCatchingKRisException[]
    }

    void processWithProblems() throws IOException {
        // tag::processWithProblems[]
        final List<RisImportResult> results = KRisIO.processWithProblems("import.ris");

        for (final RisImportResult result : results) {
            System.out.println(result.getRecord().getTitle()
                + " (lines " + result.getFirstLineNumber() + "-" + result.getLastLineNumber() + ")");
            for (final RisImportProblem problem : result.getProblems()) {
                System.out.println("  " + problem.getSeverity() + " " + problem.getKind()
                    + " in line " + problem.getLineNumber() + ": " + problem.getRawValue());
            }
        }
        // end::processWithProblems[]
    }

    void processToLazyStream() throws IOException {
        // tag::processToLazyStream[]
        try (final Stream<RisRecord> records = KRisIO.processToLazyStream("import.ris")) {
            records.forEach(record -> System.out.println(record.getTitle()));
        }
        // end::processToLazyStream[]
    }

    void processToLazyStreamWithProblems() throws IOException {
        // tag::processToLazyStreamWithProblems[]
        try (final Stream<RisImportResult> results = KRisIO.processToLazyStreamWithProblems("import.ris")) {
            results
                .filter(result -> !result.getProblems().isEmpty())
                .forEach(result -> System.out.println(result.getProblems()));
        }
        // end::processToLazyStreamWithProblems[]
    }

    void processList() {
        // tag::processList[]
        final List<String> lines = List.of(); // TODO
        final List<RisRecord> records = KRis.processList(lines);
        // end::processList[]
        System.out.println(records);
    }

    void processListWithProblems() {
        // tag::processListWithProblems[]
        final List<String> lines = List.of(); // TODO
        final List<RisImportResult> results = KRis.processListWithProblems(lines);
        // end::processListWithProblems[]
        System.out.println(results);
    }

    void processObservables() {
        // tag::processObservables[]
        final Observable<String> lines = Observable.fromIterable(List.of()); // TODO
        final List<RisRecord> records = new ArrayList<>();

        KRis.processObservables(lines).blockingSubscribe(records::add);
        // end::processObservables[]
    }

    void processObservablesWithProblems() {
        // tag::processObservablesWithProblems[]
        final Observable<String> lines = Observable.fromIterable(List.of()); // TODO
        final List<RisImportResult> results = new ArrayList<>();

        KRis.processObservablesWithProblems(lines).blockingSubscribe(results::add);
        // end::processObservablesWithProblems[]
    }

    void tagValues() throws IOException {
        // tag::tagValues[]
        final RisRecord record = KRisIO.process("import.ris").get(0);

        record.tagValues().forEach((tag, value) -> System.out.println(tag + ": " + value));
        // end::tagValues[]
    }

    //endregion

    void getListOfRisTagsAsString() {
        // tag::getListOfRisTagsAsString[]
        List<String> namesOfAllRisTags = KRis.risTagNames();
        // end::getListOfRisTagsAsString[]
        System.out.println(namesOfAllRisTags);
    }

    @Test
    void dummyTest() {
        assertEquals(true, true);
    }
}
