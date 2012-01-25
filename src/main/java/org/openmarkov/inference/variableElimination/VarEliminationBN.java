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
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.inference.StrategyUtilities;
import org.openmarkov.core.inference.annotation.InferenceAnnotation;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.UtilMarkovNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.EvidencePotentials;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.canoAndMoral.CanoMoralElimination;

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
@InferenceAnnotation(name="VariableElimination for BN")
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

    /*
     * @Override public void setEvidence(EvidenceCase evidence) {
     * super.setEvidence(evidence); //varEliminationBNState =
     * VarEliminationBNStateType.INITIALIZED; }
     */
    /**
     * @param evidence <code>EvidenceCase</code>
     * @see openmarkov.inference.Evaluation#individualProbabilities(EvidenceCase)
     * @return The individual probabilities of all the variables not included in
     *         the evidence(<code>HashMap</code> of key = variable name (
     *         <code>String</code>) and value = probability (a
     *         <code>Potential</code>) of one <code>variable</code>).
     * @throws NormalizeNullVectorException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEvaluableNetworkException
     * @throws NonProjectablePotentialException
     */
    public HashMap<Variable, Potential> individualProbabilities ()
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException
    {
        ArrayList<Variable> variablesOfInterest = probNet.getChanceAndDecisionVariables ();
        return individualProbabilities2 (variablesOfInterest);
    }

    /**
     * @param variablesOfInterest <code>ArrayList</code> of <code>Variable</code>
     *            s.
     * @param evidence <code>EvidenceCase</code>.
     * @return A <code>HashMap</code> with a potential for each variable
     *         identified by the variable name
     * @throws NormalizeNullVectorException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEvaluableNetworkException
     * @throws NonProjectablePotentialException
     */
    @SuppressWarnings("unchecked")
    public HashMap<Variable, Potential> individualProbabilities (ArrayList<Variable> variablesOfInterest,
                                                                 EvidenceCase evidence)
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException
    {
        // Variables of interest not observed
        ArrayList<Variable> variablesOfInterestClon = (ArrayList<Variable>) variablesOfInterest.clone ();
        variablesOfInterestClon.removeAll (evidence.getVariables ());
        ProbNet prunedNet = ProbNetOperations.getPruned (probNet, variablesOfInterestClon, evidence);
        VarEliminationBN eliminationOnPrunedNet = new VarEliminationBN (prunedNet);
        return EvidencePotentials.addEvidencePotentials (eliminationOnPrunedNet.individualProbabilities2 (variablesOfInterestClon),
                                                         variablesOfInterestClon, evidence);
    }

    /**
     * @param variableOfInterest. <code>Variable</code>
     * @param evidence <code>EvidenceCase</code>.
     * @return A <code>HashMap</code> with a potential for each variable
     *         identified by the variable name
     * @throws NormalizeNullVectorException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEvaluableNetworkException
     * @throws NonProjectablePotentialException
     */
    public Potential individualProbability (Variable variableOfInterest)
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException
    {
        ArrayList<Variable> variablesOfInterest = new ArrayList<Variable> (1);
        variablesOfInterest.add (variableOfInterest);
        VarEliminationBN elimination = new VarEliminationBN (probNet);
        return DiscretePotentialOperations.normalize (elimination.getJointProbability (variablesOfInterest,
                                                                                       null));
    }

    /**
     * @param queryVariables <code>ArrayList</code> of <code>Variable</code>s.
     * @return One potential with the <code>variablesOfInterest</code>
     *         probability table.
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NonProjectablePotentialException
     */
    public Potential getJointProbability (ArrayList<Variable> queryVariables,
                                          InferenceOptions inferenceOptions)
        throws NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException
    {
        // Run a new elimination of variables on a pruned network
        ProbNet prunedProbNet = ProbNetOperations.getPruned (probNet, queryVariables, evidence);
        VarEliminationBN eliminationOnPrunedNet = new VarEliminationBN (prunedProbNet);
        return eliminationOnPrunedNet.joinProbability2 (queryVariables);
    }

    /**
     * Projects the evidence in the received <code>prunedNet</code> and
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
     * @throws NoFindingException
     */
    protected Potential joinProbability2 (ArrayList<Variable> queryVariables)
        throws NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NonProjectablePotentialException
    {
        Potential joinPotential = null;
        // builds a MarkovNet with the TablePotentials obtained when projecting
        // the potentials of the ProbNet according to the evidence
        // potentials has been projected while pruning
        ArrayList<TablePotential> projectedTablePotentials;
        try
        {
            projectedTablePotentials = probNet.tableProjectPotentials (evidence);
            removeConstantPotentials (projectedTablePotentials);
            ProbNet markovNet = UtilMarkovNet.buildMarkovNet (projectedTablePotentials);
            ArrayList<Variable> variablesToEliminate = markovNet.getVariables ();
            variablesToEliminate.removeAll (queryVariables);
            // create an instance of an elimination heuristic
            EliminationHeuristic heuristic = new CanoMoralElimination (markovNet,
                                                                       variablesToEliminate);
            pNESupport = markovNet.getPNESupport ();
            // register the created heuristic as listener
            pNESupport.addUndoableEditListener (heuristic);
            // swaps probNet and markovNet
            // ProbNet oldProbNet = pNESupport.swapNetwork(markovNet);
            // eliminate variables
            Variable variableToDelete = heuristic.getVariableToDelete ();
            while (variableToDelete != null)
            {
                variableToDelete = removeVariable (variableToDelete, heuristic, markovNet);
            }
            // removes the heuristic from pNESupport
            pNESupport.removeUndoableEditListener (heuristic);
            // Restore probNet in pNESupport
            pNESupport = probNet.getPNESupport ();
            // Remaining potential in markovNet can be a projected potential, so
            // we
            // calculate the join potential using the method
            // multiplyAndEliminate
            // that produces a normal potential with a new table
            ArrayList<Potential> remainingPotentials = markovNet.getPotentials ();
            ArrayList<Variable> emptyList = new ArrayList<Variable> ();
            joinPotential = DiscretePotentialOperations.multiplyAndEliminate (remainingPotentials,
                                                                              emptyList);
        }
        catch (WrongCriterionException e)
        {
            // Unreachable code because Bayesian networks do not have utilities
        }
        return joinPotential;
    }

    /**
     * Removes constant potentials (only have one value in attribute values)
     * @param projectedTablePotentials
     */
    private void removeConstantPotentials (Collection<TablePotential> projectedTablePotentials)
    {
        ArrayList<TablePotential> toRemovePotentials = new ArrayList<TablePotential> ();
        for (TablePotential potential : projectedTablePotentials)
        {
            if (potential.values.length == 1)
            {
                toRemovePotentials.add (potential);
            }
        }
        for (TablePotential potential : toRemovePotentials)
        {
            projectedTablePotentials.remove (potential);
        }
    }

    /**
     * It is invoked from individualProbabilities when a prune, common to all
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
     */
    protected HashMap<Variable, Potential> individualProbabilities2 (ArrayList<Variable> variablesOfInterest)
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException
    {
        HashMap<Variable, Potential> individualProbabilities = new HashMap<Variable, Potential> ();
        // compute the posterior probability of each interest variable
        for (Variable variable : variablesOfInterest)
        {
            ArrayList<Variable> queryVariable = new ArrayList<Variable> (1);
            queryVariable.add (variable);
            ProbNet rePrunedNet = ProbNetOperations.getPruned (probNet, queryVariable, evidence);
            ProbNetOperations.projectEvidence (rePrunedNet, evidence);
            VarEliminationBN specificElimination = new VarEliminationBN (rePrunedNet);
            individualProbabilities.put (variable,
                                         specificElimination.joinProbability2 (queryVariable));
        }
        // The probabilities of the variables with evidence are also returned by
        // the method
        // These probabilities can be set from the beginning with value 1.0 for
        // the state
        // of the evidence and 0.0 for the other states
        for (Variable variable : this.evidence.getVariables ())
        {
            ArrayList<Variable> auxPotentialVariables = new ArrayList<Variable> ();
            auxPotentialVariables.add (variable);
            TablePotential auxPot = new TablePotential (auxPotentialVariables,
                                                        PotentialRole.CONDITIONAL_PROBABILITY);
            double[] auxValues = new double[variable.getNumStates ()];
            auxValues[evidence.getState (variable)] = 1.0;
            auxPot.setValues (auxValues);
            individualProbabilities.put (variable, auxPot);
        }
        ArrayList<Potential> potentials = new ArrayList<Potential> (
                                                                    individualProbabilities.values ());
        for (Potential potential : potentials)
        {
            potential = (Potential) DiscretePotentialOperations.normalize ((TablePotential) potential);
        }
        return individualProbabilities;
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
    private Variable removeVariable (Variable variable,
                                     EliminationHeuristic heuristic,
                                     ProbNet markovNet)
        throws DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        // Inform listeners that a node will be deleted
        CRemoveNodeEdit edit = new CRemoveNodeEdit (markovNet, variable);
        pNESupport.announceEdit (edit);
        pNESupport.doEdit (edit);
        // Obtains next variable
        variable = heuristic.getVariableToDelete ();
        return variable;
    }

    /** @return The algorithm name <code>String</code>. */
    public String toString ()
    {
        return this.getClass ().getSimpleName ();
    }

    @Override
    public HashMap<Variable, Potential> getIndividualProbabilities (ArrayList<Variable> variablesOfInterest)
        throws NotEnoughMemoryException,
        NormalizeNullVectorException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        return individualProbabilities ();
    }

    @Override
    public StrategyUtilities getUtilityTables ()
    {
        return null;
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
}
