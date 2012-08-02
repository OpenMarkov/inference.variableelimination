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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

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
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmTests;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.core.inference.*;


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


	@Test
	public void testGetProbsAndUtilitiesSMMWithImposedPolicy() throws NotEvaluableNetworkException, NotEnoughMemoryException, IncompatibleEvidenceException, UnexpectedInferenceException, ProbNodeNotFoundException{
		
		ProbNet network;
		Variable variableState0 = null;
		Variable variableState1 = null;
		Variable variableState2 = null;
		
		network = NetsFactory.createSMMDeadAlive();
		ProbNet expandedNetwork = FactoryExpandedSMM.constructExpandedNetwork(3, network, 0.9, false);
		addUniformPolicy(expandedNetwork,"Treatment");
		
		try {
			variableState0 = getVariableAndAssertNotNull(expandedNetwork,"State [0]");
			variableState1 = getVariableAndAssertNotNull(expandedNetwork,"State [1]");
			variableState2 = getVariableAndAssertNotNull(expandedNetwork,"State [2]");
		} catch (ProbNodeNotFoundException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}
		
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(expandedNetwork);
		ArrayList<Variable> interestVariables;
		interestVariables =  new ArrayList<>();
		interestVariables.add(variableState0);
		interestVariables.add(variableState1);
		interestVariables.add(variableState2);
		
		
		try {
			HashMap<Variable, TablePotential> probsAndUtils = algorithm.getProbsAndUtilities(interestVariables);
			checkProbabilityPotential(probsAndUtils,variableState0,0.0);
			checkProbabilityPotential(probsAndUtils,variableState1,0.4);
			checkProbabilityPotential(probsAndUtils,variableState2,0.63);
			
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
		
		
		
		
	}

	
}
