/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.openmarkov.core.action.CRemoveNodeEdit;
import org.openmarkov.core.exception.CanNotDoEditException;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NoFindingException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.IncompatibleEvidenceException;
import org.openmarkov.core.inference.StrategyUtilities;
import org.openmarkov.core.inference.annotation.InferenceAnnotation;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.UtilMarkovNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.canoAndMoral.CanoMoralElimination;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;

/**
 * Variable elimination algorithm for bayesian networks.
 * @author marias
 * @author fjdiez
 * @version 1.0
 * @since OpenMarkov 1.0
 * @see openmarkov.graphs.Graph
 * @see openmarkov.networks.EvidenceCase
 * @see openmarkov.networks.Finding
 */
@InferenceAnnotation(name="VariableElimination")
public class VarEliminationBN extends VarEliminationAlgorithm
{
    /*
     * private enum VarEliminationBNStateType { INITIALIZED, PROPAGATED; }
     */
    // private VarEliminationBNStateType varEliminationBNState;
    // Constructor
    /**
     * @param bayesNet <code>ProbNet</code>
     * @param pNESupport <code>PNESupport</code>.
     * @throws ConstraintViolationException
     */
    public VarEliminationBN (ProbNet bayesNet)
        throws NotEvaluableNetworkException
    {
        super (bayesNet);
        this.probNet = bayesNet.copy ();
        this.pNESupport = this.probNet.getPNESupport ();
        // compiled = true;
        // varEliminationBNState = VarEliminationBNStateType.INITIALIZED;
    }

    public TablePotential getJointProbability(ArrayList<Variable> queryVariables)
        throws NotEnoughMemoryException,
        IncompatibleEvidenceException,
        NormalizeNullVectorException
        {
    		TablePotential probs = null;
			try {
				probs = getJointProbability(probNet,queryVariables);
			} catch (DoEditException e) {
				e.printStackTrace();
			} catch (ConstraintViolationException e) {
				e.printStackTrace();
			} catch (CanNotDoEditException e) {
				e.printStackTrace();
			} catch (NonProjectablePotentialException e) {
				e.printStackTrace();
			}
    		return probs;
        }

    /**
     * Prunes the <code>net</code> (which would probably has been pruned before in
     * the case of computation of marginal probabilities). After that, 
     * it projects the evidence in the pruned net and
     * eliminates the variables that does not belong to
     * <code>queryVariables</code> or to the <code>evidence</code> variables.
     * When this finishes the method multiplies the remaining potentials and
     * returns them.
     * @param queryVariables <code>ArrayList</code> of <code>Variable</code>.
     * @param evidence <code>EvidenceCase</code>.
     * @return One potential with the <code>variablesOfInterest</code>
     *         probability table.
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws PotentialOperationException
     * @throws DoEditException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException 
     * @throws NormalizeNullVectorException 
     * @throws NoFindingException
     */
    protected TablePotential getJointProbability(ProbNet net, ArrayList<Variable> queryVariables)
        throws NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NonProjectablePotentialException,
        IncompatibleEvidenceException,
        NormalizeNullVectorException
    {
        TablePotential jointProbability = null;
        
     // Run a new elimination of variables on a pruned network
        ProbNet prunedProbNet = ProbNetOperations.getPruned (net, queryVariables, evidence);
        // builds a MarkovNet with the TablePotentials obtained when projecting
        // the potentials of the ProbNet according to the evidence
        // potentials have been projected while pruning
        ArrayList<TablePotential> projectedTablePotentials;
        try
        {
            projectedTablePotentials = prunedProbNet.tableProjectPotentials (evidence);
            // TODO Review for Influence Diagrams
            removeConstantPotentials (projectedTablePotentials);
            ProbNet markovNet = UtilMarkovNet.buildMarkovNet (projectedTablePotentials);
            ArrayList<Variable> variablesToEliminate = markovNet.getVariables ();
            variablesToEliminate.removeAll (queryVariables);
            // create an instance of an elimination heuristic
            //TODO Obtain heuristic using annotations
            //TODO Heuristics must be applicable to influence diagrams
            ArrayList<ArrayList<Variable>> varsForHeuristic = new ArrayList<ArrayList<Variable>>();
            varsForHeuristic.add(variablesToEliminate);
            EliminationHeuristic heuristic = new CanoMoralElimination (markovNet,
            		varsForHeuristic);
            /*EliminationHeuristic heuristic = new SimpleElimination(markovNet,
            		varsForHeuristic);*/
            // register the created heuristic as listener
            markovNet.getPNESupport ().addUndoableEditListener (heuristic);

            // eliminate variables
            Variable variableToDelete = heuristic.getVariableToDelete ();
            while (variableToDelete != null)
            {
                removeNode (variableToDelete, markovNet); 
                variableToDelete = heuristic.getVariableToDelete ();
            }
            // removes the heuristic from pNESupport
            markovNet.getPNESupport ().removeUndoableEditListener (heuristic);

            // Remaining potential in markovNet can be a projected potential, so
            // we calculate the join potential using the method multiplyAndEliminate
            // that produces a normal potential with a new table
            ArrayList<Potential> remainingPotentials = markovNet.getPotentials ();
            ArrayList<Variable> emptyList = new ArrayList<Variable> ();
            jointProbability = DiscretePotentialOperations.normalize ((TablePotential) DiscretePotentialOperations.multiplyAndEliminate (remainingPotentials,
                                                                                                                                         emptyList));
        }
        catch (WrongCriterionException e)
        {
            // Unreachable code because Bayesian networks do not have utilities
        }
        return jointProbability;
    }

    /**
     * Removes constant potentials (only have one value in attribute values)
     * @param projectedTablePotentials
     * @throws IncompatibleEvidenceException 
     */
    // TODO Review for Influence Diagrams
    private void removeConstantPotentials (Collection<TablePotential> projectedTablePotentials)
        throws IncompatibleEvidenceException
    {
        ArrayList<TablePotential> toRemovePotentials = new ArrayList<TablePotential> ();
        for (TablePotential potential : projectedTablePotentials)
        {
            if (potential.values.length == 1)
            {
//                if (potential.values[0] == 0)
//                {
//                    throw new IncompatibleEvidenceException();
//                }
                toRemovePotentials.add (potential);
            }
        }
        for (TablePotential potential : toRemovePotentials)
        {
            projectedTablePotentials.remove (potential);
        }
    }

    
    /**
     * It is invoked from getIndividualProbabilities when a prune, common to all
     * the variables of interest, has been perform. This method performs, for
     * each variable of interest, a second pruning. The probabilities of the
     * variables with evidence are also returned by the method. These
     * probabilities can be set from the beginning with value 1.0 for the state
     * of the evidence and 0.0 for the other states
     * @param variablesOfInterest <code>ArrayList</code> of
     *            <code>Variable</code>.
     * @param evidence <code>EvidenceCase</code>.
     * @return the probabilities or each variable in a <code>HashMap</code> with
     *         <code>key = String</code> (variable name) and
     *         <code>value = Potential</code> identified by its name.
     * @throws NormalizeNullVectorException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEvaluableNetworkException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException 
     */
    protected TablePotential getIndividualProbability (ProbNet net, Variable variable)
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException,
        IncompatibleEvidenceException
    {
    	TablePotential individualProbability;
    	if (evidence.contains(variable)){
    		ArrayList<Variable> auxPotentialVariables = new ArrayList<Variable> ();
            auxPotentialVariables.add (variable);
            individualProbability = new TablePotential (auxPotentialVariables,
                                                        PotentialRole.CONDITIONAL_PROBABILITY);
            double[] auxValues = new double[variable.getNumStates ()];
            auxValues[evidence.getState (variable)] = 1.0;
            ((TablePotential)individualProbability).setValues (auxValues);
    	}
    	else{
	    	ArrayList<Variable> queryVariable = new ArrayList<Variable> (1);
	        queryVariable.add (variable);
	    	individualProbability = getJointProbability (net, queryVariable);
//	    	individualProbability = 
    	}
        
    	return individualProbability;
    }
    
    /**
     * Gets all the <code>Potential</code>s that contains the variable
     * associated to the <code>nodeToDelete</code>, multiplies them and
     * marginalizes to eliminate that variable.
     * @param variable <code>Variable</code>.
     * @param heuristic <code>EliminationHeuristic</code>.
     * @param markovNet <code>MarkovNet</code>
     * @throws DoEditException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void removeNode (Variable variable,
                                     ProbNet markovNet)
        throws DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveNodeEdit edit = new CRemoveNodeEdit (markovNet, variable);
        markovNet.doEdit (edit);
    }

    /** @return The algorithm name <code>String</code>. */
    public String toString ()
    {
        return this.getClass ().getSimpleName ();
    }

    /* (non-Javadoc)
     * @see org.openmarkov.core.inference.InferenceAlgorithm#getIndividualProbabilities(java.util.ArrayList)
     */
    public HashMap<Variable, TablePotential> getProbsAndUtilities(ArrayList<Variable> variablesOfInterest)
        throws NotEnoughMemoryException,
        NormalizeNullVectorException,
        IncompatibleEvidenceException
    {
    	HashMap<Variable, TablePotential> probs = null;
        // Variables of interest not observed
        //TODO implement it by adding unobserved variables to list
        ArrayList<Variable> unobservedVariablesOfInterest = new ArrayList<Variable>(variablesOfInterest);
        unobservedVariablesOfInterest.removeAll (evidence.getVariables ());
        // Prune the nodes that are barren for all the queries
        ProbNet prunedNet = ProbNetOperations.getPruned (probNet, unobservedVariablesOfInterest, evidence);
        
        try {
			probs = getIndividualProbabilitiesAfterFirstPrune (prunedNet, variablesOfInterest);
		} catch (DoEditException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        return probs;
        
    }
    
    /**
     * @param net
     * @param interestVariables
     * @return The individual probabilities for each interest variable. It assumes that the network
     * has been pruned if the interest variables are not all the variables in the network
     * @throws IncompatibleEvidenceException 
     * @throws NonProjectablePotentialException 
     * @throws NotEvaluableNetworkException 
     * @throws CanNotDoEditException 
     * @throws ConstraintViolationException 
     * @throws DoEditException 
     * @throws NormalizeNullVectorException 
     * @throws NotEnoughMemoryException 
     */
    private HashMap<Variable, TablePotential> getIndividualProbabilitiesAfterFirstPrune(ProbNet net,ArrayList<Variable> interestVariables) throws NotEnoughMemoryException, NormalizeNullVectorException, DoEditException, ConstraintViolationException, CanNotDoEditException, NotEvaluableNetworkException, NonProjectablePotentialException, IncompatibleEvidenceException{
    	
    	HashMap<Variable,TablePotential> individualProbabilities;
    	
    	individualProbabilities = new HashMap<Variable,TablePotential>();
    	for (Variable variable:interestVariables){
    		individualProbabilities.put(variable,getIndividualProbability(net,variable));
    	}
    	return individualProbabilities;
    }
    
    /* (non-Javadoc)
     * @see org.openmarkov.core.inference.InferenceAlgorithm#getIndividualProbabilities()
     */
    @Override
    public HashMap<Variable, TablePotential> getProbsAndUtilities ()
        throws NotEnoughMemoryException,
        NormalizeNullVectorException,
        IncompatibleEvidenceException
    {
    	ArrayList<Variable> variablesOfInterest = probNet.getChanceAndDecisionVariables ();
            HashMap<Variable, TablePotential> probs = null;
			try {
				probs = getIndividualProbabilitiesAfterFirstPrune(probNet,variablesOfInterest);
			} catch (DoEditException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (ConstraintViolationException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (CanNotDoEditException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (NotEvaluableNetworkException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (NonProjectablePotentialException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
            return probs;
    
    }
    
 
    @Override
    protected ArrayList<PNConstraint> initializeAdditionalConstraints ()
    {
        return new ArrayList<PNConstraint> ();
    }

    @Override
    protected ArrayList<NetworkType> initializeNetworkTypesApplicable ()
    {
        ArrayList<NetworkType> networkTypes;
        networkTypes = new ArrayList<NetworkType> ();
        networkTypes.add (BayesianNetworkType.getUniqueInstance ());
        return networkTypes;
    }

	@Override
	public HashMap<Variable, TablePotential> getStrategy()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getGlobalUtility() throws NotEnoughMemoryException,
			IncompatibleEvidenceException, NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}
}
