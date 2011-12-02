package org.openmarkov.inference.variableElimination;

/** @author mluque */
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;
import java.util.ArrayList;
import java.util.HashMap;
import org.openmarkov.core.model.network.EvidenceCase;

import org.openmarkov.inference.variableElimination.VarEliminationBN;
import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;


public class VarEliminationBNTest {

	private final double maxError = 1E-6;
	
	static double prevalence = 0.9;
	
	static double sensitivity = 0.95;
	static double specificity = 0.8;

	
	//Bayesian network with two nodes (X and Y) and a link X -> Y
	ProbNet probNetXY;
	ProbNet probNetABC;
	
	
	// Initialization
			@Before
			public void setUp() throws Exception {
				probNetXY = createProbNetXY();
				probNetABC = createProbNetABC();
			}
	
	// Initialization
		private static ProbNet createProbNetXY() throws Exception {
			ProbNet probNet;
			PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
						
			probNet = new ProbNet(BayesianNetworkType.getUniqueInstance());
			
			// Define the variables
			Variable variableX = new Variable("X",2);
			State[] statesOfX = {new State("present"), new State("absent")};
			variableX.setStates(statesOfX);
			
			// Define the variables
			Variable variableY = new Variable("Y",2);
			State[] statesOfY = {new State("positive"), new State("negative")};
			variableY.setStates(statesOfY);
				
			probNet.addVariable(variableX, NodeType.CHANCE);
			probNet.addVariable(variableY, NodeType.CHANCE);

			probNet.addLink(variableX,variableY, true);
				
			ArrayList<Variable> variablesX;
			variablesX = new ArrayList<Variable>();
			variablesX.add(variableX);
			
			ArrayList<Variable> variablesYX;
			variablesYX = new ArrayList<Variable>();
			variablesYX.add(variableY);
			variablesYX.add(variableX);

			double[] valuesX = {1.0-prevalence, prevalence};
			TablePotential potentialX = new TablePotential(variablesX, role, valuesX);
			probNet.addPotential (potentialX);
			
			double [] valuesYX = {specificity, 1.0-specificity, 1.0-sensitivity, sensitivity};
			TablePotential potentialYX = new TablePotential(variablesYX, role, valuesYX);
			probNet.addPotential(potentialYX);
			return probNet;
	}


		@Test
public void testAPrioriProbabilitiesProbNetXY() throws Exception {

	VarEliminationBN elimination1 = new VarEliminationBN(probNetXY, new PNESupport(probNetXY, false));
	double probPositiveY;
	double probNegativeY;

	// A priori probabilities
	try {
		HashMap<Variable, Potential> aPrioriProbabilities;
		aPrioriProbabilities = elimination1.getIndividualProbabilities();
		//Read the variables
		Variable variableX = probNetXY.getVariable("X");
		assertNotNull(variableX);
		Variable variableY = probNetXY.getVariable("Y");
		assertNotNull(variableY);
	
		// test potential probabilities
		TablePotential X = 
			(TablePotential)aPrioriProbabilities.get(variableX);
		assertEquals(1.0-prevalence, X.values[0], maxError);
		assertEquals(prevalence, X.values[1], maxError);
		TablePotential Y = 
			(TablePotential)aPrioriProbabilities.get(variableY);
		probNegativeY = prevalence*(1.0-sensitivity)+(1.0-prevalence)*specificity;
		assertEquals(probNegativeY, Y.values[0], maxError);
		probPositiveY = prevalence*sensitivity+(1.0-prevalence)*(1.0-specificity);
		assertEquals(probPositiveY, Y.values[1], maxError);
	} catch (Exception e) {
		System.err.println(e.getMessage());
		e.printStackTrace();
		fail("testIndividualProbabilitiesEvidenceCase: a priori " 
				+ "a simple Bayesian network with nodes X and Y, and the link X -> Y");
	}
}
		
		@Test
		public void testAPosterioriProbabilitiesProbNetXY() throws Exception {

			VarEliminationBN elimination1 = new VarEliminationBN(probNetXY, new PNESupport(probNetXY, false));
			double probPositiveY;
			double probNegativeY;

			try {
				HashMap<Variable, Potential> aPrioriProbabilities;
				aPrioriProbabilities = elimination1.getIndividualProbabilities();
				//Read the variables
				Variable variableX = probNetXY.getVariable("X");
				assertNotNull(variableX);
				Variable variableY = probNetXY.getVariable("Y");
				assertNotNull(variableY);
			
				// test potential probabilities
				TablePotential X = 
					(TablePotential)aPrioriProbabilities.get(variableX);
				assertEquals(1.0-prevalence, X.values[0], maxError);
				assertEquals(prevalence, X.values[1], maxError);
				TablePotential Y = 
					(TablePotential)aPrioriProbabilities.get(variableY);
				probNegativeY = prevalence*(1.0-sensitivity)+(1.0-prevalence)*specificity;
				assertEquals(probNegativeY, Y.values[0], maxError);
				probPositiveY = prevalence*sensitivity+(1.0-prevalence)*(1.0-specificity);
				assertEquals(probPositiveY, Y.values[1], maxError);
			} catch (Exception e) {
				System.err.println(e.getMessage());
				e.printStackTrace();
				fail("testIndividualProbabilitiesEvidenceCase: a priori " 
						+ "a simple Bayesian network with nodes X and Y, and the link X -> Y");
			}
		}
		
		
		@Test
		/** Performs these tests:
		 * <ol>
		 * <li>Bayesian network peque.elv. 3 nodes: A, B, C. Links: A->B, A->C, B->C
		 * <ol><li>A priori probabilities
		 * <li>A = false
		 * </ol>
		 * </ol> */
		public void testIndividualProbabilitiesProbNetABC() throws Exception {
			// load a simple bayes net
			ProbNet peque;
			peque = probNetABC;
						
			VarEliminationBN elimination1 = 
				new VarEliminationBN(peque, new PNESupport(peque, false));
			Variable variableA = peque.getVariable("A");
			assertNotNull(variableA);
			Variable variableB = peque.getVariable("B");
			assertNotNull(variableB);
			Variable variableC = peque.getVariable("C");
			assertNotNull(variableC);
			
			// A priori probabilities
			try {
				HashMap<Variable, Potential> aPrioriProbabilities;
				aPrioriProbabilities = elimination1.getIndividualProbabilities();
				// test potential probabilities
				TablePotential A = 
					(TablePotential)aPrioriProbabilities.get(variableA);
				assertEquals(0.2, A.values[0], maxError);
				assertEquals(0.8, A.values[1], maxError);
				TablePotential B = 
					(TablePotential)aPrioriProbabilities.get(variableB);
				assertEquals(0.86, B.values[0], maxError);
				assertEquals(0.14, B.values[1], maxError);
				TablePotential C = 
					(TablePotential)aPrioriProbabilities.get(variableC);
				assertEquals(0.7216, C.values[0], maxError);
				assertEquals(0.2784, C.values[1], maxError);
			} catch (Exception e) {
				System.err.println(e.getMessage());
				e.printStackTrace();
				fail("testIndividualProbabilitiesEvidenceCase: a priori " 
						+ "probabilities with peque.elv");
			}
			
			// A = absent
			EvidenceCase evidence1 = new EvidenceCase();
			evidence1.addFinding(peque, "A", "ausente");
			HashMap<Variable, Potential> aAbsentProbabilities;
			VarEliminationBN elimination2 = new VarEliminationBN(peque, null);
			elimination2.setEvidence(evidence1);
			try {
				aAbsentProbabilities = 
					elimination2.getIndividualProbabilities();
				TablePotential B = 
					(TablePotential)aAbsentProbabilities.get(variableB);
				assertEquals(0.7, B.values[0], maxError);
				assertEquals(0.3, B.values[1], maxError);
				TablePotential C = 
					(TablePotential)aAbsentProbabilities.get(variableC);
				assertEquals(0.192, C.values[0], maxError);
				assertEquals(0.808, C.values[1], maxError);
			} catch (Exception e) {
				fail("testIndividualProbabilitiesEvidenceCase: variable A = absent."
						+ " probabilities with peque.elv.\nException: " + 
						e.getMessage());
			}

			// A = present
			EvidenceCase evidence2 = new EvidenceCase();
			evidence2.addFinding(peque, "A", "presente");
			HashMap<Variable, Potential> aPresentProbabilities;
			VarEliminationBN elimination3 = new VarEliminationBN(peque, null);
			elimination3.setEvidence(evidence2);
			try {
				aPresentProbabilities = 
					elimination3.getIndividualProbabilities();
				TablePotential B = 
					(TablePotential)aPresentProbabilities.get(variableB);
				assertEquals(0.9, B.values[0], maxError);
				assertEquals(0.1, B.values[1], maxError);
				TablePotential C = 
					(TablePotential)aPresentProbabilities.get(variableC);
				assertEquals(0.854, C.values[0], maxError);
				assertEquals(0.146, C.values[1], maxError);
			} catch (Exception e) {
				fail("testIndividualProbabilitiesEvidenceCase: variable A = present"
						+ ". probabilities with peque.elv");
			}
		}

		
		private static ProbNet createProbNetABC(){
			Variable variableA;
			Variable variableB;
			Variable variableC;
			
			//probNet peque					
			//Variables
			String a = new String("A");
			String b = new String("B");
			String c = new String("C");
			
			//finite States variables
			variableA = new Variable(a,2);
			variableB = new Variable(b,2);
			variableC = new Variable(c,2);
				
					
			//additional properties
			String relevance = new String("Relevance");
			String value = new String("7.0");
				
			variableA.setAdditionalProperty(relevance,value);
			variableB.setAdditionalProperty(relevance,value);
			variableC.setAdditionalProperty(relevance,value);
			
			//Setting variable states
			State absent = new State("ausente");
			State present = new State("presente");
			State [] states= {absent, present};
			
			variableA.setStates(states);
			variableB.setStates(states);
			variableC.setStates(states); 
			
			//Potentials
			//PotentialType type = PotentialType.TABLE;
			PotentialRole role = PotentialRole.CONDITIONAL_PROBABILITY;
			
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
			double [] tableCAB ={0.15, 0.29, 0.84, 0.98, 0.85, 0.71, 0.16, 0.02};
			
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
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			try {
				peque.addLink(variableA, variableC, true);
			} catch (NodeNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			try {
				peque.addLink(variableB, variableC, true);
			} catch (NodeNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			
			
			peque.addPotential((Potential)potentialvaluesA);
			peque.addPotential((Potential)potentialvaluesBA);
			peque.addPotential((Potential)potentialvaluesCAB);
		
		
		return peque;
}


}

