package uk.gov.moj.cpp.listing.accesscontrol;

import static java.util.stream.Collectors.toList;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import uk.gov.moj.cpp.authz.drools.Action;
import uk.gov.moj.cpp.authz.drools.Outcome;

import java.beans.Introspector;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.kie.api.KieServices;
import org.kie.api.command.Command;
import org.kie.api.runtime.ExecutionResults;
import org.kie.api.runtime.StatelessKieSession;
import org.kie.internal.command.CommandFactory;
import org.mockito.MockitoAnnotations;

/**
 * Same name and API as the CPP access-control test utils' {@code BaseDroolsAccessControlTest}, so listing's
 * Drools rule tests run unchanged (but for imports — tools/migration/port_access_control.py), on the
 * classes cp-auth-rules-filter evaluates the same rules with ({@code uk.gov.moj.cpp.authz.drools.*}).
 *
 * <p>The rules run in the stateless KIE session the module's {@code META-INF/kmodule.xml} names (as before);
 * each provider mock is set as the global named after its type ({@code UserAndGroupProvider} →
 * {@code userAndGroupProvider}, the name the DRL declares); the action and a fresh {@link Outcome} are
 * inserted and the rules fired. A rule grants access by {@code $outcome.setSuccess(true)}.
 */
public abstract class BaseDroolsAccessControlTest {

    private static final String OUTCOME = "outcome";

    private final String sessionName;
    private AutoCloseable mocks;

    protected BaseDroolsAccessControlTest(final String sessionName) {
        this.sessionName = sessionName;
    }

    /** Provider type → mock, set as the DRL globals. */
    protected abstract Map<Class<?>, Object> getProviderMocks();

    @BeforeEach
    public void initialiseMocks() {
        mocks = MockitoAnnotations.openMocks(this);
    }

    @AfterEach
    public void releaseMocks() throws Exception {
        mocks.close();
    }

    protected Action createActionFor(final String actionName) {
        return new Action(actionName, Map.of());
    }

    protected ExecutionResults executeRulesWith(final Action action) {
        final StatelessKieSession session = KieServices.Factory.get().getKieClasspathContainer().newStatelessKieSession(sessionName);
        final List<Command<?>> commands = new ArrayList<>();
        getProviderMocks().forEach((type, mock) ->
                commands.add(CommandFactory.newSetGlobal(Introspector.decapitalize(type.getSimpleName()), mock)));
        commands.add(CommandFactory.newInsert(new Outcome(), OUTCOME));
        commands.add(CommandFactory.newInsert(action));
        commands.add(CommandFactory.newFireAllRules());
        return session.execute(CommandFactory.newBatchExecution(commands.stream().collect(toList())));
    }

    protected void assertSuccessfulOutcome(final ExecutionResults results) {
        assertThat("access granted", ((Outcome) results.getValue(OUTCOME)).isSuccess(), is(true));
    }

    protected void assertFailureOutcome(final ExecutionResults results) {
        assertThat("access refused", ((Outcome) results.getValue(OUTCOME)).isSuccess(), is(false));
    }
}
