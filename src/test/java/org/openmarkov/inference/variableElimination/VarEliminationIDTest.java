package org.openmarkov.inference.variableElimination;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.canonical.ICIModelType;
import org.openmarkov.core.model.network.potential.canonical.MaxPotential;
import org.openmarkov.core.model.network.potential.canonical.MinPotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

public class VarEliminationIDTest {

/*	// Attributes
	private PotentialRole roleProb = PotentialRole.CONDITIONAL_PROBABILITY;
	private PotentialRole roleUtil = PotentialRole.UTILITY;
	
	private TablePotential subPotentialLeakyC;
	private MaxPotential maxPotential;

	// Initialization
	@Before
	public void setUp() throws Exception {
		
		ProbNet probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());
		
		// Define the variables
		Variable variableX = new Variable("X");
		State[] statesOfX = {new State("present"), new State("absent")};
		variableX.setStates(statesOfX);
		
		// Define the variables
		Variable variableY = new Variable("Y");
		State[] statesOfY = {new State("positive"), new State("negative"), new State("notperformed")};
		variableY.setStates(statesOfY);
		
		Variable variableT = new Variable("T");
		State[] statesOfT = {new State("yes"), new State("no")};
		variableT.setStates(statesOfT);

		Variable variableD = new Variable("D");
		State[] statesOfD = {new State("yes"), new State("no")};
		variableD.setStates(statesOfD);
		
		Variable variableU1 = new Variable("U1");
		Variable variableU2 = new Variable("U2");
		
		
		probNet.addVariable(variableX, NodeType.CHANCE);
		probNet.addVariable(variableY, NodeType.CHANCE);
		probNet.addVariable(variableT, NodeType.DECISION);
		probNet.addVariable(variableD, NodeType.DECISION);
		probNet.addVariable(variableU1, NodeType.UTILITY);
		probNet.addVariable(variableU2, NodeType.UTILITY);
		
		
		probNet.addLink(variableX,variableY, true);
		probNet.addLink(variableT,variableY, true);
		probNet.addLink(variableY,variableD, true);
		probNet.addLink(variableX,variableU1,true);
		probNet.addLink(variableD,variableU1,true);
		probNet.addLink(variableT,variableU2,true);
		
		ArrayList<Variable> variablesX;
		variablesX = new ArrayList<Variable>();
		variablesX.add(variableX);
		

		// Conditional probability table for C: causal MIN
		ArrayList<Variable> variablesABC = new ArrayList<Variable>();
		variablesABC.add(variableC);
		variablesABC.add(variableA);
		variablesABC.add(variableB);

		double[] valuesCA = {1.0, 0.0, 0.0, 0.0, 0.3, 0.7, 0.0, 0.1, 0.9};
		ArrayList<Variable> variablesCA = new ArrayList<Variable>();
		variablesCA.add(variableC);
		variablesCA.add(variableA);
		TablePotential subPotentialCA= new TablePotential(variablesCA, role, valuesCA);
		
		double [] valuesCB ={1.0, 0.0, 0.0, 0.0, 0.2, 0.8};
		ArrayList<Variable> variablesCB = new ArrayList<Variable>();
		variablesCB.add(variableC);
		variablesCB.add(variableB);
		TablePotential subPotentialCB = new TablePotential(variablesCB, role, valuesCB);
		
		double [] valuesLeakyC ={0.989, 0.01, 0.001};
		ArrayList<Variable> variablesC = new ArrayList<Variable>();
		variablesC.add(variableC);
		subPotentialLeakyC = new TablePotential(variablesC, role, valuesLeakyC);

		maxPotential = new MaxPotential(modelType, variablesABC, role);
		maxPotential.addSubPotential(subPotentialCA);
		maxPotential.addSubPotential(subPotentialCB);
		maxPotential.addSubPotential(subPotentialLeakyC);
	}

	@Test
	public void testGetLeakPotential() throws NotEnoughMemoryException {
		assertEquals(subPotentialLeakyC, maxPotential.getLeakPotential());
	}

	@Test
	public void testGetCPT() throws NotEnoughMemoryException {
		double admissibleError = 0.000000001;
		double[] cPTValues = maxPotential.getCPT().values;
		assertEquals(0.989, cPTValues[0], admissibleError);
		assertEquals(0.01, cPTValues[1], admissibleError);
		assertEquals(0.2997, cPTValues[4], admissibleError);
		assertEquals(0.0999, cPTValues[7], admissibleError);
		assertEquals(0.0, cPTValues[15], admissibleError);
		assertEquals(0.98002, cPTValues[17], admissibleError);
	}*/

}