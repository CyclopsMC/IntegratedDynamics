package org.cyclops.integrateddynamics.gametest;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.cyclops.integrateddynamics.IntegratedDynamics;
import org.cyclops.integrateddynamics.Reference;
import org.cyclops.integrateddynamics.api.evaluate.operator.IOperator;
import org.cyclops.integrateddynamics.core.evaluate.operator.Operators;
import org.cyclops.integrateddynamics.infobook.OnTheDynamicsOfIntegrationBook;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public class GameTestsInfoBook {

    public static final String TEMPLATE_EMPTY = "empty10";
    public static final String BOOK_PATH = "/data/" + Reference.MOD_ID + "/info/on_the_dynamics_of_integration.xml";

    @GameTest(template = TEMPLATE_EMPTY)
    public void testInfoBookListsAllOperatorsOnce(GameTestHelper helper) throws Exception {
        Set<IOperator> listed = Sets.newIdentityHashSet();
        for (String query : getOperatorQueries(helper)) {
            List<IOperator> operators = OnTheDynamicsOfIntegrationBook.getOperators(query);
            helper.assertFalse(operators.isEmpty(), "No operators match '" + query + "'");
            for (IOperator operator : operators) {
                helper.assertTrue(listed.add(operator), "Operator listed more than once: " + operator.getUniqueName());
            }
        }

        Set<String> missing = Operators.REGISTRY.getOperators().stream()
                .filter(operator -> !listed.contains(operator))
                .map(operator -> operator.getUniqueName().toString())
                .collect(Collectors.toCollection(Sets::newTreeSet));
        helper.assertTrue(missing.isEmpty(), "Operators missing from the info book: " + missing);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE_EMPTY)
    public void testInfoBookOperatorListsMatchWebBook(GameTestHelper helper) throws Exception {
        for (String query : getOperatorQueries(helper)) {
            Set<String> inGame = OnTheDynamicsOfIntegrationBook.getOperators(query).stream()
                    .map(operator -> operator.getUniqueName().toString())
                    .collect(Collectors.toCollection(Sets::newTreeSet));
            Set<String> web = getOperatorIdsWebBook(query);
            helper.assertTrue(inGame.equals(web), "In-game and web book list different operators for '" + query
                    + "': only in-game " + Sets.difference(inGame, web) + ", only web " + Sets.difference(web, inGame));
        }
        helper.succeed();
    }

    private static List<String> getOperatorQueries(GameTestHelper helper) throws Exception {
        List<String> queries = Lists.newArrayList();
        try (InputStream is = IntegratedDynamics.class.getResourceAsStream(BOOK_PATH)) {
            helper.assertTrue(is != null, "Could not find the info book at " + BOOK_PATH);
            NodeList appendixLists = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(is)
                    .getElementsByTagName("appendix_list");
            for (int i = 0; i < appendixLists.getLength(); i++) {
                Element appendixList = (Element) appendixLists.item(i);
                if ((Reference.MOD_ID + ":operators_output").equals(appendixList.getAttribute("factory"))) {
                    queries.add(appendixList.getTextContent());
                }
            }
        }
        return queries;
    }

    // Mirrors InfoBookAppendixHandlerOperator of CyclopsMC/infobook-html-integrateddynamics, which only knows operator ids.
    private static Set<String> getOperatorIdsWebBook(String query) {
        Set<String> ids = Operators.REGISTRY.getOperators().stream()
                .map(operator -> operator.getUniqueName().toString())
                .collect(Collectors.toCollection(Sets::newTreeSet));
        if ("*".equals(query)) {
            return ids;
        }
        if (ids.contains(query)) {
            return Sets.newTreeSet(List.of(query));
        }
        Pattern pattern = Pattern.compile(query);
        return ids.stream()
                .filter(id -> pattern.matcher(id).find())
                .collect(Collectors.toCollection(Sets::newTreeSet));
    }

}
