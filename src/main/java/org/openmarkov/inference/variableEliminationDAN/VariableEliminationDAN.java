/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableEliminationDAN;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;

/**
 * @author mluque
 *
 */
public class VariableEliminationDAN extends VariableElimination {

	private GSDAG gsdag;

	/**
	 * @param probNet
	 * @throws NotEvaluableNetworkException
	 * @throws ProbNodeNotFoundException 
	 * @throws NodeNotFoundException 
	 */
	public VariableEliminationDAN(ProbNet probNet)
			throws NotEvaluableNetworkException, ProbNodeNotFoundException, NodeNotFoundException {
		super(probNet);
		gsdag = new GSDAG(probNet);
	}

	@Override
	protected ProbNet constructCooperPolicyNetwork(ProbNet network, InferencePurpose purpose,
			List<Variable> informationalPredecessors, List<Variable> utilityVariables) {
		return null;
	}
	
	@Override
	protected TablePotential performInference(ProbNet network, InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence) throws UnexpectedInferenceException,
			IncompatibleEvidenceException {
		MarkovDecisionNetwork markovNetworkInference = null;
		ProbNet prunedProbNet = null;
		List<TablePotential> projectedTablePotentials;
		TablePotential posteriorProbOrUtil = null;
		List<TablePotential> constantPotentials;

		prunedProbNet = network;

		try {
			projectedTablePotentials = prunedProbNet.tableProjectPotentials(evidence);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			throw new IncompatibleEvidenceException("Unexpected inference exception :"
					+ e1.getMessage());
		}

		// Remove constant potentials
		constantPotentials = removeConstantPotentials(projectedTablePotentials, purpose);
		
		// Build equivalent Markov network by projecting the potentials of the ProbNet according to the evidence 
		try {
			markovNetworkInference = new MarkovDecisionNetwork(prunedProbNet, projectedTablePotentials,true);
		} catch (WrongGraphStructureException e) {
			throw new UnexpectedInferenceException(e.getMessage());
		}
		GSDAGNode sink = (GSDAGNode) gsdag.sink;
		
		sink.setPotentials(markovNetworkInference);
		
		performInferenceInGSDAGNode(sink, purpose,queryVariables,evidence, constantPotentials);
			
		posteriorProbOrUtil = calculatePosteriorProbOrUtil(purpose,markovNetworkInference,((GSDAGNode) gsdag.root).getPosteriorUtility(),constantPotentials,queryVariables);
		
		return posteriorProbOrUtil;
		
	}
	
	
	/**
	 * This method has been designed to be used in both states: PRERESOLUTION
	 * and POSTRESOLUTION. It implements the basic variable elimination scheme.
	 * In PRESOLUTION state it computes the optimized policies and the global
	 * utility. In POSTRESOLUTION state it calculates the posterior
	 * probabilities and utilities.
	 * 
	 * @param network
	 * @param constantPotentials 
	 * @throws WrongCriterionException
	 */
	private void performInferenceInGSDAGNode(GSDAGNode gsdagNode,InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence, List<TablePotential> constantPotentials)
			throws UnexpectedInferenceException, IncompatibleEvidenceException {
		
		switch (gsdagNode.type) {
		case BRANCH:
			gsdagNode.setEvaluated(collectResultPotentialsFromChildren());
			break;
		case CHANCE:
		case DECISION:
			List<Variable> variablesToEliminate = new ArrayList<Variable>();
			// Build list of variables to eliminate
			for (ProbNode probNode : gsdagNode.getProbNodes()) {
				variablesToEliminate.add(probNode.getVariable());
			}
		
			variablesToEliminate.removeAll(queryVariables);
		
			MarkovDecisionNetwork potentials = gsdagNode.getPotentials();
			gsdagNode.setPosteriorUtility(performVariableEliminationScheme(purpose, queryVariables, evidence,
				constantPotentials, conditioningVariables, variablesToEliminate, potentials));
			gsdagNode.setEvaluated(true);
		}
		
		for(SkeletonNode parent:gsdagNode.getParents()){
			GSDAGNode gsdagNodeParent = (GSDAGNode) parent;
			gsdagNodeParent.setPotentials((MarkovDecisionNetwork) gsdagNode.getPotentials().copy());
			performInferenceInGSDAGNode(gsdagNodeParent,purpose,queryVariables,evidence,constantPotentials);
		}
			
	}

	private boolean collectResultPotentialsFromChildren() {
		return false;
	}


}
