/*
 * Copyright 2015 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Intervention;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.variableElimination.action.CERemoveChanceVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit;
import org.openmarkov.inference.variableElimination.model.CEP;

/**
 * Essential variable elimination algorithm for Bayesian networks and influence diagrams.
 * @author marias
 */
public class VariableEliminationEssential extends InferenceAlgorithm{

	// Attributes
	/** Decision variables with their policies. */
    private HashMap strategy;
    
    private TablePotential globalUtility;
    
    private List<Variable> variablesToEliminate;
    
    private boolean eliminationPerformed;
    
    private boolean biCriteriaAndFirstDecisionReached;

	private EliminationHeuristic heuristic;
	
	private MarkovDecisionNetwork markovDecisionNetwork;
	
	private HashMap<Variable, GTablePotential<CEP>> optimalStrategy;

    // Constructor
    /**
     * @param probNet
     * @param heuristic
     * @param variablesToEliminate
     * @throws NotEvaluableNetworkException 
     */
    public VariableEliminationEssential(
    		ProbNet probNet,
            EliminationHeuristic heuristic,
            List<Variable> variablesToEliminate) throws NotEvaluableNetworkException {
    	
        super(probNet);
        markovDecisionNetwork = new MarkovDecisionNetwork(probNet);
        this.variablesToEliminate = getIntersectionWithVariablesInProbNet(variablesToEliminate, probNet);
        
        strategy = new HashMap<Variable, Potential>();

        this.heuristic = heuristic;
        // TODO Use the method getEliminationHeuristic(.class) when the signature of the constructor changes.
        // this.heuristic = getEliminationHeuristi(heuristicClass);
        
        pNESupport = this.probNet.getPNESupport();
        pNESupport.addUndoableEditListener(heuristic);
    }

    // Methods
    public void performVariableElimination() throws IncompatibleEvidenceException {

        Variable variableToEliminate;
        while ((variableToEliminate = heuristic.getVariableToDelete()) != null) {
        	eliminateVariable(variableToEliminate);
        }
        eliminationPerformed = true;
    }

    /**
     * @param variableToDelete
     * @param isLastVariable
     * @param markovNetworkInference
     * @param decisionsUntilEnd
     * @return
     * @throws IncompatibleEvidenceException
     */
    private TablePotential eliminateVariable(
    		Variable variableToDelete) 
            		throws IncompatibleEvidenceException {

        NodeType nodeType = probNet.getNode(variableToDelete).getNodeType();

        CompoundPNEdit edit = null;
        if (nodeType == NodeType.CHANCE) {
        	if (biCriteriaAndFirstDecisionReached) {
        		edit = new CERemoveChanceVariable(markovDecisionNetwork, variableToDelete);
        	}
        	else {
                edit = new CRemoveChanceNodeVEEdit(markovDecisionNetwork, variableToDelete);        		
        	}
        } else if (nodeType == NodeType.DECISION) {
        	if (biCriteriaAndFirstDecisionReached) {
        		edit = new CERemoveDecisionVariable(markovDecisionNetwork, variableToDelete, optimalStrategy);
        	}
        	else {
        		edit = new CRemoveDecisionNodeVEEdit(markovDecisionNetwork, variableToDelete);
        	}
        }

        try {
        	markovDecisionNetwork.getPNESupport().doEdit(edit);
        } catch (DoEditException | NonProjectablePotentialException | WrongCriterionException e) {
            e.printStackTrace();  
        }

        if (nodeType == NodeType.DECISION && edit.getPolicy() != null) {
            strategy.put(variableToDelete, edit.getPolicy());
        }
        return edit != null ? edit.getUtility() : null;
    }

    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return strategy;
    }

    // TODO This method must be used in the future when the signature of the constructor changes the EliminationHeuristic parameter by a .class object.
    /**
     * Creates an <code>EliminationHeuristic</code> object given the <code>Class</code> of an 
     * elimination heuristic, the <code>probNet</code> and the <code>List</code> of <code>List</code>
     * of <code>variables</code> in <code>variablesToEliminate</code>
     * @param heuristicClass. <code>Class</code>
     * @return <code>EliminationHeuristic</code>
     */
    private EliminationHeuristic getEliminationHeuristic(Class heuristicClass) {
    	EliminationHeuristic eliminationHeuristic = null;
    	try {
    		eliminationHeuristic = (EliminationHeuristic)heuristicClass.getConstructor(ProbNet.class, List.class).
    				newInstance(probNet, variablesToEliminate);
		} catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException
				| NoSuchMethodException | SecurityException e) {
			e.printStackTrace();
		}
    	return eliminationHeuristic;
    }

	@Override
	public Intervention getOptimalStrategy()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Potential getOptimizedPolicy(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Potential getExpectedUtilities(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getGlobalUtility()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			List<Variable> variablesOfInterest)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getJointProbability(List<Variable> variables)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}
    
    /**
     * @param variables. <code>Collection</code> of <code>Variable</code>s.
     * @param probNet
     * @return List of variables to eliminate that are included in <code>probNet</code>.
     */
    private List<Variable> getIntersectionWithVariablesInProbNet(
    		Collection<Variable> variables,
            ProbNet probNet) {
    	HashSet<Variable> intersection = new HashSet<Variable>(variables);
        HashSet<Variable> networkVariables = new HashSet<Variable>(probNet.getVariables());
        intersection.retainAll(networkVariables);
        return new ArrayList<Variable>(intersection);
    }

}