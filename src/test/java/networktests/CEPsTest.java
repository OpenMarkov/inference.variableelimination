package networktests;

import static org.junit.Assert.*;

import org.junit.Test;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.variableElimination.VariableEliminationCore;
import org.openmarkov.inference.variableElimination.networks.Networks;

public class CEPsTest {

	@Test
	public void test() throws UnexpectedInferenceException {
		Networks networks = new Networks();
		ProbNet probNet = networks.buildID_CEA_minimal_java();
		VariableEliminationCore variableElimination = new VariableEliminationCore(probNet, null);
	}

}
