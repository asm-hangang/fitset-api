package com.fitset.core.infra;

import java.util.Arrays;
import org.springframework.context.annotation.ImportSelector;
import org.springframework.core.type.AnnotationMetadata;

class FitsetConfigImportSelector implements ImportSelector {

    @Override
    public String[] selectImports(AnnotationMetadata metadata) {
        FitsetConfigGroup[] groups = (FitsetConfigGroup[]) metadata
                .getAnnotationAttributes(EnableFitsetConfig.class.getName())
                .get("value");
        return Arrays.stream(groups)
                .map(group -> group.getConfigClass().getName())
                .toArray(String[]::new);
    }
}
