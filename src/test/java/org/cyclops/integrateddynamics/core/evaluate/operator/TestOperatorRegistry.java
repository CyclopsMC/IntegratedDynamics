package org.cyclops.integrateddynamics.core.evaluate.operator;

import com.google.common.collect.Lists;
import org.cyclops.cyclopscore.helper.CyclopsCoreInstance;
import org.cyclops.integrateddynamics.ModBaseMocked;
import org.cyclops.integrateddynamics.api.evaluate.operator.IOperator;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * Tests for the operator registry.
 * @author rubensworks
 */
public class TestOperatorRegistry {

    static { CyclopsCoreInstance.MOD = new ModBaseMocked(); }

    @Test
    public void testOperatorsInCategoryKeepRegistrationOrder() {
        for (String category : Operators.REGISTRY.getOperators().stream().map(IOperator::getUnlocalizedCategoryName).distinct().toList()) {
            List<IOperator> expected = Operators.REGISTRY.getOperators().stream()
                    .filter(operator -> operator.getUnlocalizedCategoryName().equals(category))
                    .collect(Collectors.toList());
            assertThat(category, Lists.newArrayList(Operators.REGISTRY.getOperatorsInCategory(category)), is(expected));
        }
    }

}
