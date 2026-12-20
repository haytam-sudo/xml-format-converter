package org.example.xmlconverter.core;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;
import org.yaml.snakeyaml.resolver.Resolver;

/**
 * Reads YAML into the shared tree model and writes the tree as block-style YAML.
 *
 * <p>Plain scalars are kept as strings (only {@code null}/{@code ~} are special), because XML has no
 * types of its own: {@code 2024-01-05} must stay that text rather than become a timestamp, and
 * {@code 007} must not lose its leading zeros. The XSD decides what the text has to look like.
 */
public class YamlCodec {

    private static final class StringScalarResolver extends Resolver {
        @Override
        protected void addImplicitResolvers() {
            addImplicitResolver(Tag.NULL, NULL, "~nN\0");
            addImplicitResolver(Tag.NULL, EMPTY, null);
        }
    }

    private Yaml newYaml() {
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setAllowDuplicateKeys(false);
        loaderOptions.setMaxAliasesForCollections(50); // guard against "billion laughs"
        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        dumperOptions.setIndent(2);
        dumperOptions.setIndicatorIndent(2);
        dumperOptions.setIndentWithIndicator(true);
        dumperOptions.setWidth(120);
        return new Yaml(new SafeConstructor(loaderOptions), new Representer(dumperOptions),
                dumperOptions, loaderOptions, new StringScalarResolver());
    }

    public Object read(String yaml) {
        if (yaml == null || yaml.isBlank()) {
            throw new ConversionException("YAML input is empty");
        }
        try {
            return newYaml().load(yaml);
        } catch (MarkedYAMLException e) {
            Mark mark = e.getProblemMark();
            String where = mark == null ? "" : " (line %d, column %d)".formatted(mark.getLine() + 1, mark.getColumn() + 1);
            throw new ConversionException("Malformed YAML: " + e.getProblem() + where, e);
        } catch (YAMLException e) {
            throw new ConversionException("Malformed YAML: " + e.getMessage(), e);
        }
    }

    public String write(Object tree) {
        return newYaml().dump(tree);
    }
}
