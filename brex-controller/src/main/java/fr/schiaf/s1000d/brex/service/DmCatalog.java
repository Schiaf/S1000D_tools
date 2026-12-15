package fr.schiaf.s1000d.brex.service;

import fr.schiaf.s1000d.brex.report.Report.ReportError;
import fr.schiaf.s1000d.brex.report.Report.SkippedFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import javax.xml.transform.sax.SAXSource;
import net.sf.saxon.s9api.DocumentBuilder;
import net.sf.saxon.s9api.Processor;
import net.sf.saxon.s9api.QName;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.XPathCompiler;
import net.sf.saxon.s9api.XdmItem;
import net.sf.saxon.s9api.XdmNode;
import org.springframework.stereotype.Service;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;

/**
 * Charge les fichiers XML d'un dossier et distingue Data Modules, fichiers ignorés et erreurs.
 */
@Service
public class DmCatalog {

    /** Contenu d'un dossier analysé. */
    record Catalog(int filesScanned, List<DmFile> dms, List<ReportError> errors, List<SkippedFile> skipped) {
    }

    private static final QName SCHEMA_LOCATION =
            new QName("http://www.w3.org/2001/XMLSchema-instance", "noNamespaceSchemaLocation");
    private static final String IDENT_SECTION = "/dmodule/identAndStatusSection/";
    private static final Pattern DMC_IN_FILE_NAME = Pattern.compile("^(DMC-[^_.]+)", Pattern.CASE_INSENSITIVE);

    private final Processor processor;

    /**
     * @param processor processeur Saxon partagé
     */
    public DmCatalog(Processor processor) {
        this.processor = processor;
    }

    /**
     * Parcourt récursivement le dossier et charge tous les fichiers {@code *.xml}, triés par chemin.
     *
     * @param folder dossier d'entrée
     * @return catalogue des Data Modules, erreurs et fichiers ignorés
     * @throws UncheckedIOException si le parcours du dossier échoue
     */
    Catalog load(Path folder) {
        List<Path> files = listXmlFiles(folder);
        XPathCompiler xpath = processor.newXPathCompiler();
        List<DmFile> dms = new ArrayList<>();
        List<ReportError> errors = new ArrayList<>();
        List<SkippedFile> skipped = new ArrayList<>();
        for (Path path : files) {
            String relative = relativePath(folder, path);
            XdmNode document;
            try {
                document = parse(path);
            } catch (IOException e) {
                errors.add(new ReportError(relative, dmcFromFileName(path), "FILE_UNREADABLE", e.getMessage()));
                continue;
            } catch (SaxonApiException | SAXException | ParserConfigurationException e) {
                errors.add(new ReportError(relative, dmcFromFileName(path), "XML_MALFORMED", e.getMessage()));
                continue;
            }
            try {
                XdmItem dmCodeNode = xpath.evaluateSingle(IDENT_SECTION + "dmAddress/dmIdent/dmCode", document);
                if (dmCodeNode == null) {
                    skipped.add(new SkippedFile(relative, "NOT_A_DATA_MODULE"));
                    continue;
                }
                dms.add(toDmFile(xpath, relative, document, (XdmNode) dmCodeNode));
            } catch (SaxonApiException e) {
                errors.add(new ReportError(relative, dmcFromFileName(path), "DM_UNREADABLE", e.getMessage()));
            }
        }
        return new Catalog(files.size(), dms, errors, skipped);
    }

    private DmFile toDmFile(XPathCompiler xpath, String relative, XdmNode document, XdmNode dmCodeNode)
            throws SaxonApiException {
        XdmItem brexNode = xpath.evaluateSingle(
                IDENT_SECTION + "dmStatus/brexDmRef/dmRef/dmRefIdent/dmCode", document);
        XdmItem issueNode = xpath.evaluateSingle(IDENT_SECTION + "dmAddress/dmIdent/issueInfo", document);
        XdmItem languageNode = xpath.evaluateSingle(IDENT_SECTION + "dmAddress/dmIdent/language", document);
        int issueNumber = 0;
        int inWork = 0;
        if (issueNode != null) {
            issueNumber = toInt(((XdmNode) issueNode).attribute("issueNumber"));
            inWork = toInt(((XdmNode) issueNode).attribute("inWork"));
        }
        String language = "";
        if (languageNode != null) {
            String isoCode = ((XdmNode) languageNode).attribute("languageIsoCode");
            String country = ((XdmNode) languageNode).attribute("countryIsoCode");
            language = isoCode == null || country == null ? "" : isoCode + "-" + country;
        }
        XdmNode root = (XdmNode) xpath.evaluateSingle("/*", document);
        String schema = DmFile.schemaFileName(root.getAttributeValue(SCHEMA_LOCATION));
        return new DmFile(relative, document, DmCode.from(dmCodeNode),
                brexNode == null ? null : DmCode.from((XdmNode) brexNode), issueNumber, inWork, language, schema);
    }

    private XdmNode parse(Path path) throws IOException, SaxonApiException, SAXException,
            ParserConfigurationException {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        XMLReader reader = factory.newSAXParser().getXMLReader();
        // Les DOCTYPE des DM déclarent des entités ICN (NDATA) : le DOCTYPE doit être accepté, sans charger de ressource externe.
        DocumentBuilder builder =processor.newDocumentBuilder();
        // L'erreur est déjà rapportée via XML_MALFORMED : on évite le doublon que Saxon écrit sur stderr.
        builder.setErrorReporter(error -> { });
        return builder.build(new SAXSource(reader, new InputSource(path.toUri().toString())));
    }

    private List<Path> listXmlFiles(Path folder) {
        try (Stream<Path> walk = Files.walk(folder)) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".xml"))
                    .sorted(Comparator.comparing(path -> relativePath(folder, path)))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String relativePath(Path folder, Path path) {
        return folder.relativize(path).toString().replace('\\', '/');
    }

    private static String dmcFromFileName(Path path) {
        Matcher matcher = DMC_IN_FILE_NAME.matcher(path.getFileName().toString());
        return matcher.find() ? matcher.group(1) : null;
    }

    private static int toInt(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
