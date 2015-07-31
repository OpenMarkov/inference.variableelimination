/*
 * Copyright 2015 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.CostEffectivenessException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.MulticriteriaOptions.Type;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.Criterion;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.*;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.action.CRemoveBCChanceVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveBCDecisionVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveUCChanceVariableEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveUCDecisionVariableEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveVariableEdit;
import org.openmarkov.inference.variableElimination.action.CreatePotentialUtility;

/**
 * Essential variable elimination algorithm for Bayesian networks and influence diagrams.
 * @author Manuel Arias
 */
public class VariableEliminationCore {

	// Attributes
	/** Minimum threshold by default. */
	protected static final double defLambdaMin = 0.0;
	
	/** Higher threshold by default. */
	protected static final double defLambdaMax = Double.POSITIVE_INFINITY;
	
	/** Minimum threshold applicable to this case. */
	protected double lambdaMin;
	
	/** Higher threshold applicable to this case. */
	protected double lambdaMax;

	private ProbNet markovDecisionNetwork;
	
	private PNESupport pneSupport;
	
	/** Decision variables with their policies. */
	private Map<Variable, TablePotential> optimalStrategy;	
	
    /** In case of decision variables, the last utility is used to update the strategy. */
    private TablePotential lastUtility;
    
    private TablePotential lastProbability;
    
    private boolean isBiCriteria;
    
    private boolean firstDecisionReached;

	private EliminationHeuristic heuristic;
	
    // Constructors
    /**
     * @param markovDecisionNetwork <code>ProbNet</code>
     * @param heuristic <code>EliminationHeuristic</code>
     * @throws UnexpectedInferenceException
     */
    public VariableEliminationCore(
    		ProbNet markovDecisionNetwork,
            EliminationHeuristic heuristic) 
            		throws UnexpectedInferenceException {

    	initialize(markovDecisionNetwork, heuristic);
		performVariableElimination();
    }

	/**
     * @param markovDecisionNetwork <code>ProbNet</code>
     * @param heuristic <code>EliminationHeuristic</code>
     * @param lambdaMin <code>double</code>
     * @param lambdaMax <code>double</code>
	 * @throws UnexpectedInferenceException 
     */
    public VariableEliminationCore(
    		ProbNet markovDecisionNetwork,
            EliminationHeuristic heuristic,
            double lambdaMin,
            double lambdaMax) 
            		throws UnexpectedInferenceException {
    	
    	initialize(markovDecisionNetwork, heuristic);
        if (isBiCriteria) {
        	this.lambdaMin = lambdaMin;
        	this.lambdaMax = lambdaMax;
        } else {
        	throw new UnexpectedInferenceException(
        			"The values lambdaMin and lambdaMax have no sense in uni-criteria analysis.");
        }
		performVariableElimination();
    }
    	
	// Methods
    private void performVariableElimination() 
    		throws UnexpectedInferenceException {

    	Variable variableToEliminate;
    	while ((variableToEliminate = heuristic.getVariableToDelete()) != null) {
   			eliminateVariable(variableToEliminate);
    	}
    }

    /**
     * @param variableToDelete
     * @throws UnexpectedInferenceException 
     * @throws NotEvaluableNetworkException 
     */
    private void eliminateVariable(Variable variableToDelete) 
            		throws UnexpectedInferenceException {

        NodeType nodeType = markovDecisionNetwork.getNode(variableToDelete).getNodeType();
        CRemoveVariableEdit edit = null;
        
        try {
        	if (nodeType == NodeType.CHANCE) { // Remove chance variable
        		if (isBiCriteria && firstDecisionReached) { // Cost-effectiveness chance variable
        			edit = new CRemoveBCChanceVariable(markovDecisionNetwork, variableToDelete);
        		}
        		else { // Uni-criteria chance variable 
        			edit = new CRemoveUCChanceVariableEdit(markovDecisionNetwork, variableToDelete);
        		}
        	} else { // Remove decision variable
        		if (isBiCriteria) { // Cost-effectiveness decision variable
        			if (!firstDecisionReached) { // Convert to Cost-effectiveness network
        				firstDecisionReached = true;

						// TODO - Codigo añadido
						// Join all the utility potentials into a GTablePotential of CEPs
						ArrayList<TablePotential> costPotentials = new ArrayList<TablePotential>();
						ArrayList<TablePotential> effectivenessPotentials = new ArrayList<TablePotential>();

						for(Potential potential : markovDecisionNetwork.getPotentialsByRole(PotentialRole.UTILITY)){
							markovDecisionNetwork.removePotential(potential);
							if(potential.getUtilityVariable().getDecisionCriterion().getCECriterion().equals(
									Criterion.CECriterion.Cost)){
								costPotentials.add(potential.getCPT());
							} else {
								effectivenessPotentials.add(potential.getCPT());
							}
						}

						TablePotential costPotential = DiscretePotentialOperations.sum(costPotentials);
						TablePotential effectivenessPotential = DiscretePotentialOperations.sum(effectivenessPotentials);

						try {
							GTablePotential utilityPotential = CreatePotentialUtility.createCEPotential(
									costPotential, effectivenessPotential, lambdaMin, lambdaMax);
							markovDecisionNetwork.addPotential(utilityPotential);
						} catch (CostEffectivenessException e) {
							e.printStackTrace();
						}
						// BORRADO: createCEDataStructures();
						// TODO - Fin codigo añadido
        			}
        			edit = new CRemoveBCDecisionVariable(markovDecisionNetwork, variableToDelete, optimalStrategy);
        		}
        		else { // Uni-criterion case
        			edit = new CRemoveUCDecisionVariableEdit(markovDecisionNetwork, variableToDelete);
        		}
        	}

        	pneSupport.doEdit(edit);
        	updateStategy(edit, variableToDelete, nodeType);
        	setLastUtilityAndUpdateWithConstantUtilitiesIfNecessary(edit);

        } catch (DoEditException | NonProjectablePotentialException | 
        		WrongCriterionException e) {
        	throw new UnexpectedInferenceException(e.getMessage());  
        }
    }
    
    /**
     * @return <code>Map</code> with key = <code>Variable</code> and value = <code>Potential</code>
     * @throws UnexpectedInferenceException
     */
    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return optimalStrategy;
    }

	/**
	 * @return <code>Intervention</code>
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 */
	public Intervention getIntervention() {
		Intervention[] interventions = lastUtility.interventions;
		return interventions != null ? interventions[0] : null;
	}

	/**
	 * @param decisionVariable
	 * @return The policy of <code>decisionVariable</code>. <code>Potential</code>
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 */
	public Potential getOptimizedPolicy(Variable decisionVariable) {
		return (Potential)optimalStrategy.get(decisionVariable);
	}

	/**
	 * @return. <code>TablePotential</code>
	 */
	public TablePotential getUtility() {
		// Get utility potentials
		List<TablePotential> potentials = convertToTablePotentials(markovDecisionNetwork.getAllPotentials());
		List<TablePotential> probPotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		DiscretePotentialOperations.classifyProbAndUtilityPotentials(
				potentials, probPotentials, utilityPotentials);
		
		TablePotential utility = null;
		if (utilityPotentials.size() == 0) {
			utility = lastUtility; // Last not null utility potential
		} else {
			if (isBiCriteria) {
				utility = utilityPotentials.get(0); // There is always only one.
			} else {
				utility = DiscretePotentialOperations.sum(utilityPotentials);
			}
		}
		return utility;
	}

	/**
	 * @return A <code>TablePotential</code> whose unique variable is the received variable.
	 * @throws UnexpectedInferenceException 
	 */
	public TablePotential getProbability() {
		
		// Get probability potentials
		List<TablePotential> potentials = convertToTablePotentials(markovDecisionNetwork.getAllPotentials());
		List<TablePotential> probPotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		DiscretePotentialOperations.classifyProbAndUtilityPotentials(
				potentials, probPotentials, utilityPotentials);
		
		TablePotential probability = null;
		if (probPotentials.size() == 0) {
			probability = lastProbability; // Last not null probability potential
		} else {
			probability = DiscretePotentialOperations.multiply(probPotentials);
		}
		return probability;
	}

	/**
	 * When the variable is a decision, adds its policy to <code>optimalStrategy</code>.
	 * @param edit <code>CRemoveVariableEdit</code>
	 * @param variableToDelete <code>Variable</code>
	 * @param nodeType <code>NodeType</code>
	 */
	private void updateStategy(CRemoveVariableEdit edit, Variable variableToDelete, NodeType nodeType) {
        if (nodeType == NodeType.DECISION) { 
    		optimalStrategy.put(variableToDelete, edit.getPolicy());
        }        	
	}

	/**
	 * @param edit <code>CRemoveVariableEdit</code>
	 */
	private void setLastUtilityAndUpdateWithConstantUtilitiesIfNecessary(
			CRemoveVariableEdit edit) {

		lastUtility = edit.getLastUtility();
		Collection<TablePotential> constantPotentials = markovDecisionNetwork.getConstantPotentials();
		if (!isBiCriteria && lastUtility != null && lastUtility.values.length == 1 && constantPotentials != null) {
			// lastUtility is the sum of the constant utility potentials. 
			// Instead of calling the method to sum potentials, in this particular case we can do faster in the following way:
			lastUtility = new TablePotential(null, PotentialRole.UTILITY); 
			for (TablePotential constantPotential : constantPotentials) {
				if (constantPotential.isUtility()) {
					lastUtility.values[0] += constantPotential.values[0];
				}
			}
		}
		TablePotential possibleLastProbability = edit.getLastProbability(); 
		if (possibleLastProbability != null && possibleLastProbability.values.length > 1) {
			lastProbability = edit.getLastProbability();
		}
	}

	/**
	 * Initializes the cost-effectiveness node.
	 * @throws NotEvaluableNetworkException
	 */
	private void createCEDataStructures() throws NotEvaluableNetworkException {
		
		// Creates one utility that is a GTablePotential with a CEP potential 
		// and removes the Cost and Effectiveness utilities.
		try {


			// TODO - Eliminar la creación de la red
			markovDecisionNetwork = CreatePotentialUtility.getInitializedID(markovDecisionNetwork,lambdaMin, lambdaMax);
		} catch (CostEffectivenessException e) {
			throw new NotEvaluableNetworkException(e.getMessage());
		}
	}

	/**
	 * @param potentials <code>Collection</code> of <code>Potential</code>s
	 * @return <code>List</code> of <code>TablePotential</code>s
	 */
	private List<TablePotential> convertToTablePotentials(Collection<Potential> potentials) {

		List<TablePotential> tablePotentials = new ArrayList<TablePotential>(potentials.size());
		for (Potential potential : potentials) {
			tablePotentials.add((TablePotential)potential);
		}
		return tablePotentials;
	}

	/**
	 * Common code of the two constructors.
	 * @param markovDecisionNetwork
	 * @param heuristic
	 */
	private void initialize(ProbNet markovDecisionNetwork, EliminationHeuristic heuristic) {

		this.markovDecisionNetwork = markovDecisionNetwork;
        this.heuristic = heuristic;
        
        pneSupport = markovDecisionNetwork.getPNESupport();
        pneSupport.addUndoableEditListener(heuristic);

        isBiCriteria = this.markovDecisionNetwork.getInferenceOptions().getMultiCriteriaOptions().
        		getMulticriteriaType() == Type.COST_EFFECTIVENESS;

        if (isBiCriteria) {
        	lambdaMin = defLambdaMin;
        	lambdaMax = defLambdaMax;
        } else {
			optimalStrategy = new HashMap<Variable, TablePotential>();
		}
	}

}