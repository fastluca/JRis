package ch.difty.kris.guide;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import ch.difty.kris.KRis;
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
    void processReader() throws IOException {
        // tag::processReader[]
        try (final BufferedReader reader = new BufferedReader(new FileReader("import.ris"))) {
            final List<RisRecord> records = KRisIO.process(reader);
        }
        // end::processReader[]
    }

    void processFile() throws IOException {
        // tag::processFile[]
        final File file = new File("import.ris");
        final List<RisRecord> records = KRisIO.process(file);
        // end::processFile[]
        System.out.println(records);
    }

    void processInputStream() throws IOException {
        // tag::processInputStream[]
        try (InputStream s = new BufferedInputStream(new FileInputStream("import.ris"))) {
            final List<RisRecord> records = KRisIO.process(s);
        }
        // end::processInputStream[]
    }

    void processPath() throws IOException {
        // tag::processPath[]
        final List<RisRecord> records = KRisIO.process("import.ris");
        // end::processPath[]
        System.out.println(records);
    }

    void processReaderAsStream() throws IOException {
        // tag::processReaderAsStream[]
        try (final BufferedReader reader = new BufferedReader(new FileReader("import.ris"))) {
            final Stream<RisRecord> records = KRisIO.processToStream(reader);
        }
        // end::processReaderAsStream[]
    }

    void processFileAsStream() throws IOException {
        // tag::processFileAsStream[]
        final File file = new File("import.ris");
        final Stream<RisRecord> records = KRisIO.processToStream(file);
        // end::processFileAsStream[]
        System.out.println(records);
    }

    void processInputStreamAsStream() throws IOException {
        // tag::processInputStreamAsStream[]
        try (InputStream s = new BufferedInputStream(new FileInputStream("import.ris"))) {
            final Stream<RisRecord> records = KRisIO.processToStream(s);
        }
        // end::processInputStreamAsStream[]
    }

    void processPathAsStream() throws IOException {
        // tag::processPathAsStream[]
        final Stream<RisRecord> records = KRisIO.processToStream("import.ris");
        // end::processPathAsStream[]
        System.out.println(records);
    }

    void passRisLinesAsList() {
        // tag::passRisLinesAsList[]
        final List<String> lines = List.of(); // TODO
        List<RisRecord> records = KRis.processList(lines);
        // end::passRisLinesAsList[]
        System.out.println(records);
    }

    void processObservables() {
        // tag::processObservables[]
        final List<RisRecord> risRecords = new ArrayList<>();
        final List<String> lines = new ArrayList<>();
        final Observable<String> observable = Observable.fromIterable(lines);

        KRis
            .processObservables(observable)
            .blockingSubscribe(risRecords::add);
        // end::processObservables[]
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

    void processToStreamWithProblems() throws IOException {
        // tag::processToStreamWithProblems[]
        try (Stream<RisImportResult> results = KRisIO.processToStreamWithProblems("import.ris")) {
            results
                .filter(result -> !result.getProblems().isEmpty())
                .forEach(result -> System.out.println(result.getProblems()));
        }
        // end::processToStreamWithProblems[]
    }

    void passRisLinesWithProblemsAsList() {
        // tag::passRisLinesWithProblemsAsList[]
        final List<String> lines = List.of(); // TODO
        final List<RisImportResult> results = KRis.processListWithProblems(lines);
        // end::passRisLinesWithProblemsAsList[]
        System.out.println(results);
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
