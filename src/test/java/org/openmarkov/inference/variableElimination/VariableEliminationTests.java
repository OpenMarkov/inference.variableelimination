/*
 * Copyright 2011 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

/** @author mluque */
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.*;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.inference.FactoryExpandedSMM;
import org.openmarkov.core.inference.FactoryExpandedSMMTest;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmTests;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.TablePotentialTest;
import org.openmarkov.core.model.network.potential.UniformPotential;


public class VariableEliminationTests extends InferenceAlgorithmTests {

	
	// Initialization
	@Before
	public void setUp() throws Exception {

		super.setUp();
		maxError = 1E-6;
	}

	
	@Override
	public InferenceAlgorithm buildInferenceAlgorithm(ProbNet probNet) throws NotEvaluableNetworkException {
		
		return new VariableElimination(probNet);
	}

	
	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testImposePoliciesIDDiagnosisProblem()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet network;
		
		network = NetsFactory.createInfluenceDiagramDiagnosisProblem();
		addUniformPolicy(network,"D");	
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(network);
		
		try {
			// test max expected utility
			Double meuEvaluation = algorithm.getGlobalUtility().values[0];
			assertEquals(90.2, meuEvaluation, maxError);
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
	}
	
	
	
	private void addUniformPolicy(ProbNet network, String nameDecision) throws ProbNodeNotFoundException {
		ArrayList<Variable> variables;
		Potential potentialD;
		
		Variable variableD = network.getVariable(nameDecision);
		variables = new ArrayList<>();
		variables.add(variableD);
		potentialD = new UniformPotential(variables,PotentialRole.CONDITIONAL_PROBABILITY);
		network.addPotential(potentialD);
	}


	/**
	 * @throws NotEvaluableNetworkException
	 * @throws NotEnoughMemoryException
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 * @throws ProbNodeNotFoundException
	 * Test the method getGlobalUtility with a SMM without state variable (only decision and utility nodes).
	 */
		@Test
	public void testGetGlobalUtilityConditioningVariablesSMMWithoutStateVariable() throws NotEvaluableNetworkException, NotEnoughMemoryException, IncompatibleEvidenceException, UnexpectedInferenceException, ProbNodeNotFoundException{
		
		ProbNet network;
		//Decision criteria
		Variable variableDC = null;
		//Decision treatment
		Variable variableTreatment = null;
		
		double qoLTreat = 1.0;
		double qoLNoTreat = 0.9;
		int costTreat = 40000;
		int costNoTreat = 0;
		network = NetsFactory.createSMMWithoutStateVariable(qoLTreat,qoLNoTreat,costTreat,costNoTreat);
		int numSlices = 10;
		double discount = 0.01;
		
		ProbNet expandedNetwork = FactoryExpandedSMM.constructExpandedNetwork(numSlices, network, discount*100.0, true);
		//addUniformPolicy(expandedNetwork,"Treatment");
		
		try {
			variableDC = expandedNetwork.getDecisionCriteriaVariable();
			assertNotNull(variableDC);
			variableTreatment = getVariableAndAssertNotNull(expandedNetwork,"Treatment");		
		} catch (ProbNodeNotFoundException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(expandedNetwork);
		ArrayList<Variable> conditioningVariables;
		conditioningVariables =  new ArrayList<>();
		conditioningVariables.add(variableDC);
		conditioningVariables.add(variableTreatment);
		algorithm.setConditioningVariables(conditioningVariables);
		
		TablePotential globalUtility = null;
		try {
			globalUtility = algorithm.getGlobalUtility();
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
			
			//Create a potential with the expected results
			double ratio = 1.0 / (1.0 + discount);
			double sumQoLTreatTerms = FactoryExpandedSMMTest.sumTermsGeometricProgression(qoLTreat, ratio, numSlices);
			double sumQoLNoTreatTerms = FactoryExpandedSMMTest.sumTermsGeometricProgression(qoLNoTreat, ratio, numSlices);
				ArrayList<Variable> variablesUtil;

			variablesUtil = new ArrayList<>();
			try {
				variablesUtil.add(expandedNetwork.getVariable("Treatment"));
			} catch (ProbNodeNotFoundException e) {
				e.printStackTrace();
			}
			variablesUtil.add(expandedNetwork.decisionCriteria);
			TablePotential expectedPotential = null;
			try {
				expectedPotential = new TablePotential(variablesUtil, PotentialRole.UTILITY);
			} catch (NotEnoughMemoryException e) {
				e.printStackTrace();
			}
			// TODO We should consider here the order of the states of
			// DecisionCriteria variable
			double values[] = { costTreat, costNoTreat, sumQoLTreatTerms, sumQoLNoTreatTerms };
			expectedPotential.setValues(values);
			
			//Compare the global utility potential of the expanded network with the expected results
			TablePotentialTest.checkEqualPotentials(globalUtility, expectedPotential, maxError);
		
		
		
		
		
	}
	
	
	/**
	 * @throws NotEvaluableNetworkException
	 * @throws NotEnoughMemoryException
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 * @throws ProbNodeNotFoundException
	 * Test the method getGlobalUtility with SMM "dead-alive" and taking 5 slices (states variables from S0 to S4).
	 */
	@Test
	public void testGetGlobalUtilityConditioningVariablesSMMWithStateVariable() throws NotEvaluableNetworkException, NotEnoughMemoryException, IncompatibleEvidenceException, UnexpectedInferenceException, ProbNodeNotFoundException{
		
		ProbNet network;
		//Decision criteria
		Variable variableDC = null;
		//Decision treatment
		Variable variableTreatment = null;
		
		double qoLTreat = 0.8;
		double qoLNoTreat = 1.0;
		int costTreat = 40000;
		int costNoTreat = 0;
		double probAliveIfTreat=0.7;
		double probAliveIfNoTreat=0.5;
		network = NetsFactory.createSMMWithStateVariable(qoLTreat,qoLNoTreat,costTreat,costNoTreat,probAliveIfTreat,probAliveIfNoTreat);
		int numSlices = 5;
		double discount = 0.01;
		
		ProbNet expandedNetwork = FactoryExpandedSMM.constructExpandedNetwork(numSlices, network, discount*100.0, true);
		//addUniformPolicy(expandedNetwork,"Treatment");
		
		try {
			variableDC = expandedNetwork.getDecisionCriteriaVariable();
			assertNotNull(variableDC);
			variableTreatment = getVariableAndAssertNotNull(expandedNetwork,"Treatment");		
		} catch (ProbNodeNotFoundException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(expandedNetwork);
		ArrayList<Variable> conditioningVariables;
		conditioningVariables =  new ArrayList<>();
		conditioningVariables.add(variableDC);
		conditioningVariables.add(variableTreatment);
		algorithm.setConditioningVariables(conditioningVariables);
		
		TablePotential globalUtility = null;
		try {
			globalUtility = algorithm.getGlobalUtility();
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
			
			//Create a potential with the expected results
		//	double ratio = 1.0 / (1.0 + discount);
		//	double sumQoLTreatTerms = FactoryExpandedSMMTest.sumTermsGeometricProgression(qoLTreat, ratio, numSlices);
		//	double sumQoLNoTreatTerms = FactoryExpandedSMMTest.sumTermsGeometricProgression(qoLNoTreat, ratio, numSlices);
				ArrayList<Variable> variablesUtil;

			variablesUtil = new ArrayList<>();
			try {
				variablesUtil.add(expandedNetwork.getVariable("Treatment"));
			} catch (ProbNodeNotFoundException e) {
				e.printStackTrace();
			}
			variablesUtil.add(expandedNetwork.decisionCriteria);
			TablePotential expectedPotential = null;
			try {
				expectedPotential = new TablePotential(variablesUtil, PotentialRole.UTILITY);
			} catch (NotEnoughMemoryException e) {
				e.printStackTrace();
			}
			// TODO We should consider here the order of the states of
			// DecisionCriteria variable
			double values[] = { costTreat, costNoTreat, 2.18964653807167, 1.92150855732336 };
			expectedPotential.setValues(values);
			
			//Compare the global utility potential of the expanded network with the expected results
			TablePotentialTest.checkEqualPotentials(globalUtility, expectedPotential, maxError);
		
	}
	
/*	*//**
	 * @throws NotEvaluableNetworkException
	 * @throws NotEnoughMemoryException
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 * @throws ProbNodeNotFoundException
	 * Test the method getGlobalUtility with SMM "dead-alive" and taking 5 slices (states variables from S0 to S4).
	 *//*
	@Test
	public void testGetProbsAndUtilitiesConditioningVariablesSMMWithStateVariable() throws NotEvaluableNetworkException, NotEnoughMemoryException, IncompatibleEvidenceException, UnexpectedInferenceException, ProbNodeNotFoundException{
		
		ProbNet network;
		//Decision criteria
		Variable variableDC = null;
		//Decision treatment
		Variable variableTreatment = null;
		HashMap<Variable, TablePotential> probsAndUtilities = null;
		
		double qoLTreat = 0.8;
		double qoLNoTreat = 1.0;
		int costTreat = 40000;
		int costNoTreat = 0;
		double probAliveIfTreat=0.7;
		double probAliveIfNoTreat=0.5;
		network = NetsFactory.createSMMWithStateVariable(qoLTreat,qoLNoTreat,costTreat,costNoTreat,probAliveIfTreat,probAliveIfNoTreat);
		int numSlices = 2;
		double discount = 0.01;
		ArrayList<String> names;
		
		ProbNet expandedNetwork = FactoryExpandedSMM.constructExpandedNetwork(numSlices, network, discount, true);
		//addUniformPolicy(expandedNetwork,"Treatment");
		
		try {
			variableDC = expandedNetwork.getDecisionCriteriaVariable();
			assertNotNull(variableDC);
			variableTreatment = getVariableAndAssertNotNull(expandedNetwork,"Treatment");		
		} catch (ProbNodeNotFoundException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(expandedNetwork);
		ArrayList<Variable> conditioningVariables;
		conditioningVariables =  new ArrayList<>();
		conditioningVariables.add(variableDC);
		conditioningVariables.add(variableTreatment);
		algorithm.setConditioningVariables(conditioningVariables);
		
		ArrayList<Variable> interestVariables = new ArrayList<>();
		names = new ArrayList<>();
		for (int i=0;i<numSlices;i++){
			names.add("QoL ["+i+"]");
		}
		
		for (String auxName:names){
			interestVariables.add(expandedNetwork.getVariable(auxName));
		}
		
		
		TablePotential globalUtility = null;
		try {
			probsAndUtilities = algorithm.getProbsAndUtilities(interestVariables);
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
			
			//Create a potential with the expected results
		//	double ratio = 1.0 / (1.0 + discount);
		//	double sumQoLTreatTerms = FactoryExpandedSMMTest.sumTermsGeometricProgression(qoLTreat, ratio, numSlices);
		//	double sumQoLNoTreatTerms = FactoryExpandedSMMTest.sumTermsGeometricProgression(qoLNoTreat, ratio, numSlices);
				ArrayList<Variable> variablesUtil;
				

			variablesUtil = new ArrayList<>();
			try {
				variablesUtil.add(expandedNetwork.getVariable("Treatment"));
			} catch (ProbNodeNotFoundException e) {
				e.printStackTrace();
			}
			variablesUtil.add(expandedNetwork.decisionCriteria);
			TablePotential expectedPotential = null;
			try {
				expectedPotential = new TablePotential(variablesUtil, PotentialRole.UTILITY);
			} catch (NotEnoughMemoryException e) {
				e.printStackTrace();
			}
			// TODO We should consider here the order of the states of
			// DecisionCriteria variable
			double values[] = { costTreat, costNoTreat, 2.18964653807167, 1.92150855732336 };
			expectedPotential.setValues(values);
			
			//Compare the global utility potential of the expanded network with the expected results
			TablePotentialTest.checkEqualPotentials(globalUtility, expectedPotential, maxError);
		
	}*/
	
	
	/**
	 * @throws NotEvaluableNetworkException
	 * @throws NotEnoughMemoryException
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 * @throws ProbNodeNotFoundException
	 * Test the method getProbsAndUtilities with the SMM "dead-alive" by imposing uniform policy in the "Treatment" decision.
	 */
	@Test
	public void testGetProbsAndUtilitiesSMMWithUniformImposedPolicy() throws NotEvaluableNetworkException, NotEnoughMemoryException, IncompatibleEvidenceException, UnexpectedInferenceException, ProbNodeNotFoundException{
		
		ProbNet network;
		Variable variableState0 = null;
		Variable variableState1 = null;
		Variable variableState2 = null;
		Variable variableState3 = null;
		Variable variableState4 = null;
		int numSlices = 2;
		
		network = NetsFactory.createSMMDeadAlive();
		ProbNet expandedNetwork = FactoryExpandedSMM.constructExpandedNetwork(numSlices, network, 0.9, false);
		addUniformPolicy(expandedNetwork,"Treatment");
		
		try {
			variableState0 = getVariableAndAssertNotNull(expandedNetwork,"State [0]");
			variableState1 = getVariableAndAssertNotNull(expandedNetwork,"State [1]");
		/*	variableState2 = getVariableAndAssertNotNull(expandedNetwork,"State [2]");
			variableState3 = getVariableAndAssertNotNull(expandedNetwork,"State [3]");
			variableState4 = getVariableAndAssertNotNull(expandedNetwork,"State [4]");*/
			
		} catch (ProbNodeNotFoundException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(expandedNetwork);
		ArrayList<Variable> interestVariables;
		interestVariables =  new ArrayList<>();
		interestVariables.add(variableState0);
		interestVariables.add(variableState1);
		/*interestVariables.add(variableState2);
		interestVariables.add(variableState3);
		interestVariables.add(variableState4);*/
		
		//Add utility nodes of QoL
		ArrayList<String> names = new ArrayList<>();
		for (int i=0;i<numSlices;i++){
			names.add("QoL ["+i+"]");
		}
		
		for (String auxName:names){
			interestVariables.add(expandedNetwork.getVariable(auxName));
		}
		
		
		try {
			HashMap<Variable, TablePotential> probsAndUtils = algorithm.getProbsAndUtilities(interestVariables);
			checkProbabilityPotential(probsAndUtils,variableState0,0.0);
			checkProbabilityPotential(probsAndUtils,variableState1,0.4);
		/*	checkProbabilityPotential(probsAndUtils,variableState2,0.63);
			checkProbabilityPotential(probsAndUtils,variableState3,0.766);
			checkProbabilityPotential(probsAndUtils,variableState4,0.8487);*/
			
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
		
		
		
		
	}

	
}
