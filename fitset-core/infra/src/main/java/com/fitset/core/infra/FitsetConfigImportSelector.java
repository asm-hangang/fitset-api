package com.fitset.core.infra;

import static java.util.Objects.requireNonNull;

import java.util.Arrays;
import java.util.Map;
import org.springframework.context.annotation.ImportSelector;
import org.springframework.core.type.AnnotationMetadata;

class FitsetConfigImportSelector implements ImportSelector {

    @Override
    public String[] selectImports(AnnotationMetadata metadata) {
        Map<String, Object> attributes =
                requireNonNull(metadata.getAnnotationAttributes(EnableFitsetConfig.class.getName()));
        FitsetConfigGroup[] groups = (FitsetConfigGroup[]) attributes.get("value");
        return Arrays.stream(groups)
                .map(group -> group.getConfigClass().getName())
                .toArray(String[]::new);
    }
}
