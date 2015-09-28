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
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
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
	
    private boolean isCostEffectiveness;
    
	private EliminationHeuristic heuristic;
	
	/** Decision variables with their policies. */
	private Map<Variable, TablePotential> optimalStrategy;	
	
    private boolean firstDecisionReached;

	private PNESupport pneSupport;
	
    /** In case of decision variables, the last utility is used to update the strategy. */
    private TablePotential lastUtility;
    
    private TablePotential lastProbability;
    
    // Constructors
    /**
     * @param markovDecisionNetwork <code>ProbNet</code>
     * @param heuristic <code>EliminationHeuristic</code>
     * @param isCostEffectiveness <code>boolean</code>
     * @throws UnexpectedInferenceException
     */
    public VariableEliminationCore(
    		ProbNet markovDecisionNetwork,
            EliminationHeuristic heuristic,
            boolean isCostEffectiveness) 
            		throws UnexpectedInferenceException {

    	initialize(markovDecisionNetwork, heuristic, isCostEffectiveness);
		performVariableElimination();
    }

	/**
	 * This constructor must be used only in bi-criteria analysis.
     * @param markovDecisionNetwork <code>ProbNet</code>
     * @param heuristic <code>EliminationHeuristic</code>
     * @param isCostEffectiveness <code>boolean</code>
     * @param lambdaMin <code>double</code>
     * @param lambdaMax <code>double</code>
	 * @throws UnexpectedInferenceException 
     */
    public VariableEliminationCore(
    		ProbNet markovDecisionNetwork,
            EliminationHeuristic heuristic,
            boolean isCostEffectiveness,
            double lambdaMin,
            double lambdaMax)
            	throws UnexpectedInferenceException {
    	
    	initialize(markovDecisionNetwork, heuristic, isCostEffectiveness);
       	this.lambdaMin = lambdaMin;
       	this.lambdaMax = lambdaMax;
		performVariableElimination();
    }
    	
	// Methods
    /**
     * @throws UnexpectedInferenceException 
     */
    private void performVariableElimination() 
            		throws UnexpectedInferenceException {

    	Variable variableToDelete;
    	while ((variableToDelete = heuristic.getVariableToDelete()) != null) {
/*			System.out.println("Variable to delete: " + variableToDelete.getName());
			try {

				List<TablePotential> probPotentials = new ArrayList<>();

				for (Potential potential : markovDecisionNetwork.getPotentials(markovDecisionNetwork.getVariable("Implants used [1]"))) {
					if (potential.getPotentialRole() != PotentialRole.UTILITY) {
						probPotentials.add((TablePotential) potential);
					}
				}
				System.out.println("Prob num potentials size: " + probPotentials.size());
			} catch (NodeNotFoundException e) {
				e.printStackTrace();
			}*/

			NodeType nodeType = markovDecisionNetwork.getNode(variableToDelete).getNodeType();
    		CRemoveVariableEdit edit = null;

    		if (nodeType == NodeType.CHANCE) { // Remove chance variable
    			if (isCostEffectiveness && firstDecisionReached) { // Cost-effectiveness chance variable
    				edit = new CRemoveBCChanceVariable(markovDecisionNetwork, variableToDelete);
    			}
    			else { // Uni-criteron chance variable. If no decision has been eliminated yet, the elimination of a 
    				// chance variable in the uni-criterion case and in the cost-effectiveness case is ALMOST identical  
    				edit = new CRemoveUCChanceVariableEdit(markovDecisionNetwork, variableToDelete);
    			}
    		} else { // Remove decision variable
    			if (isCostEffectiveness) { // Cost-effectiveness decision variable
    				if (!firstDecisionReached) { // Convert to Cost-effectiveness network
    					firstDecisionReached = true;
    					createCEPPotential();
    				}
    				edit = new CRemoveBCDecisionVariable(markovDecisionNetwork, variableToDelete, optimalStrategy);
    			}
    			else { // Uni-criterion case
    				edit = new CRemoveUCDecisionVariableEdit(markovDecisionNetwork, variableToDelete);
    			}
    		}

    		try {
    			pneSupport.doEdit(edit);
/*				try {
					//System.out.println("Potentials of Internal device age 2: " + markovDecisionNetwork.getNode("Internal device age 2 [1]").getPotentials());
					//System.out.println("Potentials of Internal device failure 2: " + markovDecisionNetwork.getNode("Internal device failure 2 [1]").getPotentials().size());

					for (Potential potential : markovDecisionNetwork.getPotentials()) {
						if (potential.getPotentialRole() != PotentialRole.UTILITY &&
								potential.getPotentialRole() != PotentialRole.CONDITIONAL_PROBABILITY &&
								potential.getPotentialRole() != PotentialRole.JOINT_PROBABILITY)
						System.out.println("Potential role: " + potential.getPotentialRole());
					}

					System.out.println("Diff: " + (markovDecisionNetwork.getPotentials().size() -
							markovDecisionNetwork.getPotentialsByRole(PotentialRole.UTILITY).size() -
							markovDecisionNetwork.getPotentialsByRole(PotentialRole.CONDITIONAL_PROBABILITY).size() -
							markovDecisionNetwork.getPotentialsByRole(PotentialRole.JOINT_PROBABILITY).size()));



				} catch (Exception e) {
					e.printStackTrace();
				}*/
    		} catch (DoEditException | NonProjectablePotentialException
    				| WrongCriterionException e) {
    			throw new UnexpectedInferenceException(e.getMessage());
    		}

/*			for (Node node : markovDecisionNetwork.getNodes(NodeType.CHANCE)) {
				List<Potential> utilityPotentials = new ArrayList<>();
				List<Potential> probPotentials = new ArrayList<>();
				for (Potential potential : node.getPotentials()) {
					if (potential.getPotentialRole() == PotentialRole.UTILITY) {
						utilityPotentials.add(potential);
					} else {
						probPotentials.add(potential);
					}
				}
				if (probPotentials != null && probPotentials.isEmpty()) {
					System.out.println("probPotentials empty");
				}
			}*/

    		if (nodeType == NodeType.DECISION) { 
    			optimalStrategy.put(variableToDelete, edit.getPolicy());
    		}        	
    		updateLastProbabilityAndUtility(edit, nodeType);
    	}
    }
    

    /**
     * Collects all the utility potentials, removes them from the network, and joins them
     * into a GTablePotential of <code>CEP</code>s, which is added to the network and returned.
     * @return a <code>GTablePotential</code> of <code>CEP</code>s */
    private GTablePotential createCEPPotential() throws UnexpectedInferenceException {
    	// Join all the utility potentials into a GTablePotential of CEPs
    	ArrayList<TablePotential> costPotentials = new ArrayList<TablePotential>();
    	ArrayList<TablePotential> effectivenessPotentials = new ArrayList<TablePotential>();

    	for(Potential potential : markovDecisionNetwork.getPotentialsByRole(PotentialRole.UTILITY)){
    		markovDecisionNetwork.removePotential(potential);
    		Variable utilityVariable = potential.getUtilityVariable();
    		if (utilityVariable == null) { 
    			throw new UnexpectedInferenceException("Potential: " + potential.toString() + 
    					"\n\nhas no utility variable.");
    		} else if (utilityVariable.getDecisionCriterion() == null) {
    			throw new UnexpectedInferenceException("Variable: " + utilityVariable.toString() + 
    					"\n\nhas no decision criterion.");    			
    		} else if (utilityVariable.getDecisionCriterion().getCECriterion() == null) {
    			throw new UnexpectedInferenceException("Variable: " + utilityVariable.toString() + 
    					"\n\nhas no CE criterion.");    			
    		}
    		if (utilityVariable.getDecisionCriterion().getCECriterion().equals(
    				Criterion.CECriterion.Cost)) {
    			costPotentials.add((TablePotential) potential);
    		} else {
    			effectivenessPotentials.add((TablePotential)potential);
    		}
    	}

    	TablePotential costPotential = DiscretePotentialOperations.sum(costPotentials);
    	TablePotential effectivenessPotential = DiscretePotentialOperations.sum(effectivenessPotentials);

    	GTablePotential utilityPotential = null;
    	try {
    		utilityPotential = CreatePotentialUtility.createCEPotential(
    				costPotential, effectivenessPotential, lambdaMin, lambdaMax);
    		markovDecisionNetwork.addPotential(utilityPotential);
    	} catch (CostEffectivenessException e) {
    		throw new UnexpectedInferenceException(e.getMessage());  
    	}
    	return utilityPotential;
    }

	/**
     * @return <code>Map</code> with key = <code>Variable</code> and value = <code>Potential</code>
     */
    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return optimalStrategy;
    }

	/**
	 * @return <code>Intervention</code>
	 */
	public Intervention getIntervention() {
		Intervention[] interventions = lastUtility.interventions;
		return interventions != null ? interventions[0] : null;
	}

	/**
	 * @param decisionVariable
	 * @return The policy of <code>decisionVariable</code>. <code>Potential</code>
	 */
	public Potential getOptimizedPolicy(Variable decisionVariable) {
		return (Potential)optimalStrategy.get(decisionVariable);
	}

	/**
	 * @return. <code>TablePotential</code>
	 * @throws UnexpectedInferenceException 
	 */
	public TablePotential getUtility() throws UnexpectedInferenceException {
		// Get utility potentials
		List<Potential> potentials = markovDecisionNetwork.getAllPotentials();
		List<TablePotential> probPotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		DiscretePotentialOperations.classifyProbAndUtilityPotentials(potentials, probPotentials, utilityPotentials);
		
		TablePotential utility;
		if (utilityPotentials.isEmpty()) {
			utility = lastUtility; // Last not null utility potential
		} else {
			if (isCostEffectiveness) {
				if (firstDecisionReached) {
					// get the only utility potential, which is a GTablePotential of CEPs. TODO - CHECK
					// utility = utilityPotentials.get(0);
					// Get the last utility potential reached
					utility = lastUtility;
				} else {
					utility = createCEPPotential();
				}
			} else {
				utility = DiscretePotentialOperations.sum(utilityPotentials);
			}
		}
		return utility;
	}

	/**
	 * @return A <code>TablePotential</code> whose unique variable is the received variable.
	 */
	public TablePotential getProbability() {
		
		// Get probability potentials
		List<Potential> potentials = markovDecisionNetwork.getAllPotentials();
		List<TablePotential> probPotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		DiscretePotentialOperations.classifyProbAndUtilityPotentials(potentials, probPotentials, utilityPotentials);
		
		TablePotential probability = null;
		if (probPotentials.isEmpty()) {
			probability = lastProbability; // Last not null probability potential
		} else {
			probability = DiscretePotentialOperations.multiply(probPotentials);
		}
		return probability;
	}

	private void updateLastProbabilityAndUtility(
			CRemoveVariableEdit edit, 
			NodeType nodeType) {

		lastUtility = edit.getLastUtility();
		
		Collection<TablePotential> constantPotentials = markovDecisionNetwork.getConstantPotentials();
		if (!isCostEffectiveness && lastUtility != null && lastUtility.values.length == 1 && constantPotentials != null) {
			// lastUtility is the sum of the constant utility potentials. 
			// Instead of calling the method to sum potentials, 
			// in this particular case we can do faster in the following way:
			lastUtility = new TablePotential(null, PotentialRole.UTILITY); 
			for (TablePotential constantPotential : constantPotentials) {
				if (constantPotential.isUtility()) {
					lastUtility.values[0] += constantPotential.values[0];
				}
			}
		}
		
		TablePotential lastProbabilityEdit = edit.getLastProbability(); 
		if (lastProbabilityEdit != null) {
			lastProbability = edit.getLastProbability();
		}
	}

	/**
	 * Common code of the two constructors.
	 * @param markovDecisionNetwork <code>ProbNet</code>
	 * @param heuristic <code>EliminationHeuristic</code>
	 * @param isCostEffectiveness
	 */
	private void initialize(ProbNet markovDecisionNetwork, 
			EliminationHeuristic heuristic, 
			boolean isCostEffectiveness){

		this.markovDecisionNetwork = markovDecisionNetwork;
        this.heuristic = heuristic;
        
        pneSupport = markovDecisionNetwork.getPNESupport();
        pneSupport.addUndoableEditListener(heuristic);

        this.isCostEffectiveness = isCostEffectiveness;

        if (isCostEffectiveness) {
        	lambdaMin = defLambdaMin;
        	lambdaMax = defLambdaMax;
		}
		optimalStrategy = new HashMap<Variable, TablePotential>();
	}

}