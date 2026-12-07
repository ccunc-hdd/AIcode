package com.huidiandian.ai.service.lowcode.helper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PageOptimizeNativeHeaderCorrectorTest {

    @Test
    void correct_rewritesNativeHeaderGetLcDataToRequest() {
        String vue = ""
                + "import request from '@/utils/request'\n"
                + "import { getLcData } from '@/api/lc/dataService'\n"
                + "const lc_lcrelateformlist_1_prop_tableName = computed(() => "
                + "__unpackNormalizeProp(\"tableName\", 'lc_jcxxtbjd'));\n"
                + "onMounted(async () => {\n"
                + "  const res = await getLcData('api_native_header_info', {\n"
                + "    activeId: activeId.value\n"
                + "  });\n"
                + "  if (res.code === 200 && res.data) {\n"
                + "    headerInfo.value = res.data;\n"
                + "  }\n"
                + "});\n";

        String corrected = PageOptimizeNativeHeaderCorrector.correct(vue);

        assertTrue(corrected.contains(
                "url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value"));
        assertTrue(corrected.contains("method: 'get'"));
        assertFalse(corrected.contains("getLcData('api_native_header_info'"));
        assertFalse(corrected.contains("from '@/api/lc/dataService'"));
    }

    @Test
    void correct_noOpWhenAlreadyUsingRequest() {
        String vue = ""
                + "const res = await request({\n"
                + "  url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value,\n"
                + "  method: 'get'\n"
                + "});\n";
        assertEquals(vue, PageOptimizeNativeHeaderCorrector.correct(vue));
    }

    @Test
    void correct_noOpWhenNoMainTableResolved() {
        String vue = ""
                + "const res = await getLcData('api_native_header_info', {\n"
                + "  activeId: activeId.value\n"
                + "});\n";
        assertEquals(vue, PageOptimizeNativeHeaderCorrector.correct(vue));
    }

    @Test
    void correct_keepsOtherGetLcDataImports() {
        String vue = ""
                + "import request from '@/utils/request'\n"
                + "import { getLcData } from '@/api/lc/dataService'\n"
                + "const lc_lcrelateformlist_1_prop_tableName = computed(() => "
                + "__unpackNormalizeProp(\"tableName\", 'lc_jcxxtbjd'));\n"
                + "await getLcData('api_native_header_info', { id: activeId.value });\n"
                + "await getLcData('api_stats_summary', {});\n";

        String corrected = PageOptimizeNativeHeaderCorrector.correct(vue);

        assertTrue(corrected.contains("from '@/api/lc/dataService'"));
        assertTrue(corrected.contains("getLcData('api_stats_summary'"));
        assertFalse(corrected.contains("getLcData('api_native_header_info'"));
    }

    @Test
    void correct_resolvesTableFromCreateLcListRuntime() {
        String vue = ""
                + "import { getLcData } from '@/api/lc/dataService'\n"
                + "const lc_lclist_1 = createLcListRuntime({\n"
                + "  tableName: 'lc_jcxxtbjd',\n"
                + "  showTree: false,\n"
                + "});\n"
                + "const res = await getLcData('api_native_header_info', {\n"
                + "  activeId: activeId.value\n"
                + "});\n";
        String corrected = PageOptimizeNativeHeaderCorrector.correct(vue);
        assertTrue(corrected.contains("url: '/lowCode/data/lc_jcxxtbjd/' + activeId.value"));
        assertFalse(corrected.contains("getLcData('api_native_header_info'"));
    }
}
