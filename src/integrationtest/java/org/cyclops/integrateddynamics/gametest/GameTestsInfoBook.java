package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Sets;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.api.evaluate.operator.IOperator;
import org.cyclops.integrateddynamics.core.evaluate.operator.Operators;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.Set;
import java.util.stream.Collectors;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsInfoBook {

    public static final String TEMPLATE_EMPTY = "empty10";
    public static final String BOOK_PATH = "/data/" + Reference.MOD_ID + "/info/on_the_dynamics_of_integration.xml";

    @GameTest(template = TEMPLATE_EMPTY)
    public void testInfoBookListsAllOperatorCategories(GameTestHelper helper) throws Exception {
        Set<String> listedCategories = Sets.newHashSet();
        try (InputStream is = IntegratedDynamics.class.getResourceAsStream(BOOK_PATH)) {
            helper.assertTrue(is != null, "Could not find the info book at " + BOOK_PATH);
            NodeList appendixLists = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(is)
                    .getElementsByTagName("appendix_list");
            for (int i = 0; i < appendixLists.getLength(); i++) {
                Element appendixList = (Element) appendixLists.item(i);
                if ((Reference.MOD_ID + ":operators_output").equals(appendixList.getAttribute("factory"))) {
                    listedCategories.add(appendixList.getTextContent());
                }
            }
        }

        Set<String> missingCategories = Operators.REGISTRY.getOperators().stream()
                .map(IOperator::getUnlocalizedCategoryName)
                .filter(category -> !listedCategories.contains(category))
                .collect(Collectors.toCollection(Sets::newTreeSet));
        helper.assertTrue(missingCategories.isEmpty(), "Operator categories missing from the info book: " + missingCategories);
        helper.succeed();
    }

}
