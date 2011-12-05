package org.openmarkov.inference.variableElimination;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import org.openmarkov.core.model.network.EvidenceCase;

import org.openmarkov.inference.variableElimination.VarEliminationBN;
import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;


import org.junit.Test;



import junit.framework.JUnit4TestAdapter;

/** Test of <code>openmarkov.inference.VariableEliminationID</code> */
public class VarEliminationIDTest {

	// Attributes
	/** Common variable for all tests */
	//private HashMap<Variable, GTablePotential<Choice>> optimalStrategy;

	private PNESupport pNESupport;

	private VarEliminationID variableElimination;
	
	private ProbNet probNetTrivial1;

		
	// Initialization
	@Before
	public void setUp() throws Exception {
		probNetTrivial1 = createProbNetTrivial1();
	}
	
	/**
	 * @return An influence diagram with four nodes: X, Y, D and U. It represents a diagnosis problem
	 */
	private ProbNet createProbNetTrivial1() {
			
			ProbNet probNet;
			PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
						
			probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());
			
			// Define the variables
			Variable variableX = new Variable("X","present","absent");
			Variable variableY = new Variable("Y","positive","negative");
			Variable variableD = new Variable("D","yes","no");
			Variable variableU = new Variable("U");
			
			//additional properties
			String relevance = new String("Relevance");
			String value = new String("7.0");
				
			variableX.setAdditionalProperty(relevance,value);
			variableY.setAdditionalProperty(relevance,value);
			variableD.setAdditionalProperty(relevance,value);
			variableU.setAdditionalProperty(relevance,value);
			
			
				
			//Potential A
			double [] tableA ={0.2, 0.8};
			
			ArrayList<Variable> variablesA = new ArrayList<Variable>();
			variablesA.add(variableA);
			
			TablePotential potentialvaluesA = new TablePotential(variablesA,role, tableA);
			
			
			//Potential BA
			double [] tableBA ={0.7, 0.3, 0.9, 0.1};
			
			ArrayList<Variable> variablesBA = new ArrayList<Variable>();;
			variablesBA.add(variableB);
			variablesBA.add(variableA);
			
			
			TablePotential potentialvaluesBA = new TablePotential(variablesBA,role,tableBA);
			
			//potencial CAB
			//double [] tableCAB ={0.15, 0.29, 0.84, 0.98, 0.85, 0.71, 0.16, 0.02};
			double [] tableCAB ={0.15, 0.85, 0.84, 0.16, 0.29, 0.71, 0.98, 0.02};
			
			ArrayList<Variable> variablesCAB = new ArrayList<Variable>();
			variablesCAB.add(variableC);
			variablesCAB.add(variableA);
			variablesCAB.add(variableB);
			
			
			//notEnoughMemoryException 
			TablePotential potentialvaluesCAB = new TablePotential(variablesCAB,role,tableCAB);
			
			ProbNet peque = new ProbNet();
			
			NodeType nodeType = NodeType.CHANCE;
			
			peque.addVariable(variableA, nodeType);
			peque.addVariable(variableB, nodeType);
			peque.addVariable(variableC, nodeType);
			
			//Links throws NodeNotFoundException
			try {
				peque.addLink(variableA, variableB, true);
			} catch (NodeNotFoundException e) {
				e.printStackTrace();
			}
			try {
				peque.addLink(variableA, variableC, true);
			} catch (NodeNotFoundException e) {
				e.printStackTrace();
			}
			try {
				peque.addLink(variableB, variableC, true);
			} catch (NodeNotFoundException e) {
				e.printStackTrace();
			}
			
			
			peque.addPotential((Potential)potentialvaluesA);
			peque.addPotential((Potential)potentialvaluesBA);
			peque.addPotential((Potential)potentialvaluesCAB);
		
		
		return peque;
		}


	/** Test for Trivial1.elv
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException 
	 * @throws ConstraintViolationException 
	 * @throws NotEvaluableNetworkException */
	@Test
	public void testTrivial1() throws NotEnoughMemoryException,
	FileNotFoundException, IOException, ParserException, 
	ProbNodeNotFoundException, ConstraintViolationException,
	NotEvaluableNetworkException {

		
		// Redo/Undo
		pNESupport = new PNESupport(probNetTrivial1, false);

		variableElimination = new VarEliminationID(probNetTrivial1, pNESupport);
		try {
			// test max expected utility
			assertEquals(2.7, 
					variableElimination.getGlobalExpectedUtility(),
					OpenMarkovTests.maxError);

			// Test optimal policy
			Variable D = probNetTrivial1.getVariable("D");
			optimalStrategy = variableElimination.optimalStrategy();
			GTablePotential<Choice> decisions = optimalStrategy.get(D);
			assertNotNull(decisions);
			ArrayList<Variable> variablesChoice = decisions.getVariables();
			assertEquals(1, variablesChoice.size());

			Variable searchedVariable = null;
			ArrayList<Variable> id1Variables = probNetTrivial1
			.getChanceAndDecisionVariables();
			for (Variable variable : id1Variables) {
				if (variable.getName().contentEquals("D")) {
					searchedVariable = (Variable) variable;
					break;
				}
			}

			int[] valuesChoice = { 0 };
			Variable decisionVariable = searchedVariable;
			Choice test = new Choice(decisionVariable, valuesChoice);
			assertEquals(test, decisions.elementTable.get(0));

			for (Variable variable : id1Variables) {
				if (variable.getName().contentEquals("Y")) {
					searchedVariable = (Variable) variable;
					break;
				}
			}
			assertTrue(decisions.getVariables().contains(searchedVariable));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}
	}

	/** Test for Trivial3Jensen
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException 
	 * @throws ConstraintViolationException 
	 * @throws NotEvaluableNetworkException */
	@Test
	public void testTrivial3Jensen() throws NotEnoughMemoryException,
			FileNotFoundException, IOException, ParserException, 
			ProbNodeNotFoundException, ConstraintViolationException, 
			NotEvaluableNetworkException {
		String netName = IOTests.testsPath + "trivial3jensen.elv";
		ProbNet id = ElviraParser.getUniqueInstance().loadProbNet(netName);
		pNESupport = new PNESupport(id, false);
		
			variableElimination = new VarEliminationID(id, pNESupport);
			try {
				assertEquals(7.3, 
						variableElimination.getMaxExpectedUtility().values[0],
						OpenMarkovTests.maxError);
				optimalStrategy = variableElimination.optimalStrategy();
				// Test optimal policy

				HashSet<Variable> variablesChoice = 
					new HashSet<Variable>(optimalStrategy.keySet());

				// Ensure that variables D1 and D2 are included in 
				// the optimal strategy
				assertTrue(UtilTestMethods.
						existsVariableName(variablesChoice, "D1"));
				assertTrue(UtilTestMethods.
						existsVariableName(variablesChoice, "D2"));
				Variable D1 = id.getVariable("D1");
				Variable D2 = id.getVariable("D2");
				Variable T = id.getVariable("T");

				GTablePotential<Choice> decisions = optimalStrategy.get(D2);
				assertEquals(2, variablesChoice.size());

				// Test for decision 2
				// Test for each configuration of D1 and D2
				// Create variables
				Choice foundChoice;
				Choice correctChoice;
				int[] correctD2Value = { 0 }; // D2 = no
				ArrayList<Variable> variablesOrdered = 
					new ArrayList<Variable>();
				variablesOrdered.add(D1);
				variablesOrdered.add(T);
				int[] coordinate = { 0, 0 };
				// Test for configuration D1=0, T=0
				foundChoice = (Choice) UtilTestMethods.getConfiguration(
						variablesOrdered, coordinate, decisions);
				correctChoice = new Choice(D2, correctD2Value);
				assertEquals(correctChoice, foundChoice);
				// Test for configuration D1=1, T=0
				coordinate[0] = 1; // D1 = 1
				foundChoice = (Choice) UtilTestMethods.getConfiguration(
						variablesOrdered, coordinate, decisions);
				correctD2Value[0] = 1; // D2 is yes
				correctChoice = new Choice(D2, correctD2Value);
				assertEquals(correctChoice, foundChoice);

				// Test for decision 1
				decisions = optimalStrategy.get(D1);
				assertNotNull(decisions);
				variablesChoice = 
					new HashSet<Variable>(decisions.getVariables());
				assertEquals(0, variablesChoice.size());
			} catch (Exception e) {
				System.err.println(e.getMessage());
				e.printStackTrace();
				fail("Exception in testTrivial3Jensen");
			}
		

		
	}

	/** test for ID1JensenCap7
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException 
	 * @throws ConstraintViolationException 
	 * @throws NotEvaluableNetworkException */
	@Test
	public void testID1JensenCap7() throws NotEnoughMemoryException,
			FileNotFoundException, IOException, ParserException, 
			ProbNodeNotFoundException, ConstraintViolationException, 
			NotEvaluableNetworkException {
		String netName = IOTests.testsPath + "ID1JensenCap7.elv";
		ProbNet id = ElviraParser.getUniqueInstance().loadProbNet(netName);

		pNESupport = new PNESupport(id, false);
		
			variableElimination = new VarEliminationID(id, pNESupport);
			try {
				assertEquals(6.5080, 
						variableElimination.getMaxExpectedUtility().values[0],
						OpenMarkovTests.maxError);
				optimalStrategy = variableElimination.optimalStrategy();
				// Test optimal policy
				// second decision
				Variable D2 = id.getVariable("D2");
				GTablePotential<Choice> decisions = optimalStrategy.get(D2);
				ArrayList<Variable> variablesChoice = decisions.getVariables();
				assertEquals(2, variablesChoice.size());
				for (int i = 0; i < decisions.elementTable.size(); i++) {
					assertEquals(1, 
							decisions.elementTable.get(i).getNumValues());
					assertEquals(0, 
							decisions.elementTable.get(i).getValues()[0]);
				}
				// first decision
				Variable D1 = id.getVariable("D1");
				decisions = optimalStrategy.get(D1);
				variablesChoice = decisions.getVariables();
				assertEquals(0, variablesChoice.size());
				assertEquals(1, decisions.elementTable.get(0).getValues()[0]);
			} catch (Exception e) {
				System.err.println(e.getMessage());
				e.printStackTrace();
				fail("Exception in testID1JensenCap7");
			}
	}

	/** test for ID1JensenCap7 
	 * @throws ParserException 
	 * @throws IOException 
	 * @throws FileNotFoundException 
	 * @throws NotEnoughMemoryException 
	 * @throws ProbNodeNotFoundException 
	 * @throws ConstraintViolationException 
	 * @throws NotEvaluableNetworkException */
	@Test
	public void testTheExample() throws NotEnoughMemoryException, 
			FileNotFoundException, IOException, ParserException, 
			ProbNodeNotFoundException, ConstraintViolationException,
			NotEvaluableNetworkException {
		String netName = IOTests.testsPath + "TheExample.elv";
		ProbNet id = ElviraParser.getUniqueInstance().loadProbNet(netName);
		pNESupport = new PNESupport(id, false);
		
			variableElimination = new VarEliminationID(id, pNESupport);
			try {
				assertEquals(6.3160, 
						variableElimination.getMaxExpectedUtility().values[0],
						OpenMarkovTests.maxError);
				optimalStrategy = variableElimination.optimalStrategy();
				// Test optimal policy
				// second decision
				Variable D2 = id.getVariable("D2");
				GTablePotential<Choice> decisions = optimalStrategy.get(D2);
				ArrayList<Variable> variablesChoice = decisions.getVariables();
				assertEquals(3, variablesChoice.size());
				int[] coordinate = { 1, 1, 1 };
				Choice choice = (Choice) UtilTestMethods.getConfiguration(
						variablesChoice, coordinate, decisions);
				assertEquals(1, choice.getValues()[0]);

				Variable D1 = id.getVariable("D1");
				decisions = optimalStrategy.get(D1);
				int[] fA0 = decisions.elementTable.get(0).getValues();
				assertEquals(1, decisions.elementTable.get(0).getNumValues());
				assertEquals(1, fA0[0]);
				int[] fA1 = decisions.elementTable.get(1).getValues();
				assertEquals(1, decisions.elementTable.get(1).getNumValues());
				assertEquals(1, fA1[0]);

			} catch (Exception e) {
				System.err.println(e.getMessage());
				e.printStackTrace();
				fail("Exception in testTheExample");
			}
	}

	/** Test for decision-test-nonNegativeUtilites-Without-SV-nodes 
	 * It is version of medical decision test problem, but with non-negative
	 * utilities and without super-value
	 * nodes (prepared for the evaluation with VarEliminationID method)
	 * @throws ParserException 
	 * @throws IOException 
	 * @throws FileNotFoundException 
	 * @throws NotEnoughMemoryException 
	 * @throws ProbNodeNotFoundException 
	 * @throws ConstraintViolationException 
	 * @throws NotEvaluableNetworkException */
	@Test
	public void testDecisionTestProblem() throws NotEnoughMemoryException, 
			FileNotFoundException, IOException, ParserException, 
			ProbNodeNotFoundException, ConstraintViolationException, 
			NotEvaluableNetworkException {
		String netName = IOTests.testsPath + 
			"decision-test-nonNegativeUtilities-Without-SV-nodes.elv";
		ProbNet id = ElviraParser.getUniqueInstance().loadProbNet(netName);
		pNESupport = new PNESupport(id, false);
		variableElimination = new VarEliminationID(id, pNESupport);
			try {
				double meu = 
					variableElimination.getMaxExpectedUtility().values[0];
				assertEquals(68.006, meu,
						OpenMarkovTests.maxError);

			} catch (Exception e) {
				System.err.println(e.getMessage());
				e.printStackTrace();
				fail("Exception in testTheExample");
			}
			variableElimination = new VarEliminationID(id, pNESupport);
		
	}
	
}
}