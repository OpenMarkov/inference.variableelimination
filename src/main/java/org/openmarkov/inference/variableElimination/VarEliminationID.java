/*
 * Copyright 2011 CISIAD, UNED, Spain Licensed under the European Union Public
 * Licence, version 1.1 (EUPL) Unless required by applicable law, this code is
 * distributed on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.Set;

import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.CanNotDoEditException;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.IncompatibleEvidenceException;
import org.openmarkov.core.inference.Strategy;
import org.openmarkov.core.inference.StrategyUtilities;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleEliminationID;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeIDEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeIDEdit;

/**
 * Variable elimination algorithm for influence diagrams keeping separated
 * chance and utility potentials.
 * @author manuel
 * @author javier
 * @version 1.0
 * @since OpenMarkov 1.0
 * @see openmarkov.graphs.Graph
 * @see openmarkov.ce.MarkovDecisionNetwork
 */
public class VarEliminationID extends VarEliminationAlgorithm
{
    private enum VarEliminationIDStates {
        INITIALIZED, EVALUATED;
    }
    /**
     * It indicates the state of the object VarEliminationID. The meaning of the
     * states are: - INITIALIZED: The ID is not evaluated. Then, every call like
     * getUtilityTables, getIndividualProbabilities, etc., requires evaluating
     * the ID. - EVALUATED: The ID is evaluated. However, some calls can require
     * additional operations. For example, getIndividualProbabilities require a
     * propagation in the policy network.
     */
    private VarEliminationIDStates varEliminationIDState;
    /** <code>MarkovDecisionNetwork</code> computed from <code>id</code> */
    private MarkovDecisionNetwork  markovDecisionNetwork;
    /**
     * <code>ArrayList</code> of <code>GTablePotential</code> of
     * <code>Choice</code>.
     */
    /*
     * private HashMap<Variable, GTablePotential<Choice>> optimalStrategy;
     */
    /**
     * Potentials saved for later explanation <code>ArrayList</code> of
     * <code>Potential</code>s.
     */
    // private ArrayList<Potential> utilitiesHistory;
    protected PNESupport           pNESupport;
    private ArrayList<Variable>    eliminationOrder;
    private ProbNet                policyNetwork;
    private Strategy               optimalStrategy;
    /**
     * ProbNet whose structure of super value nodes have been modified to have
     * only ordinary utility nodes. Its utility function is equivalent to
     * 'probNet'
     */
    private ProbNet                reducedProbNet;
    /**
     * @author mluque Contains the utility function of every utility node in the
     *         influence diagram *
     */
    public class UtilityFunctionsType
    {
        Hashtable<Variable, TablePotential> utilityFunctions;

        public Set<Variable> keySet ()
        {
            return utilityFunctions.keySet ();
        }

        public Potential get (Variable utilityNode)
        {
            return utilityFunctions.get (utilityNode);
        }
    }
    /**
     * Utility functions of all the utility nodes in the network.
     */
    UtilityFunctionsType utilityFunctions;

    // Constructor
    /**
     * @param iDiagram <code>InfluenceDiagram</code>
     * @param pNESupport <code>PNESupport</code>
     * @throws ConstraintViolationException
     * @throws NotEvaluableNetworkException
     */
    public VarEliminationID (ProbNet iDiagram)
        throws ConstraintViolationException,
        NotEvaluableNetworkException
    {
        super (iDiagram);
        this.probNet = iDiagram;
        // compiled = false;
        varEliminationIDState = VarEliminationIDStates.INITIALIZED;
        markovDecisionNetwork = null;
        this.pNESupport = probNet.getPNESupport ();
        utilityTables = new StrategyUtilities ();
        // utilitiesHistory = new ArrayList<Potential>();
    }

    @Override
    public void setImposedPolicies (ArrayList<Potential> imposedPolicies)
    {
        super.setImposedPolicies (imposedPolicies);
        varEliminationIDState = VarEliminationIDStates.INITIALIZED;
    }

    /** Returns the elimination order used during the evaluation */
    public ArrayList<Variable> getEliminationOrder ()
    {
        return eliminationOrder;
    }

    /**
     * Computes the optimal policy and the max expected utility
     * @throws WrongGraphStructureException
     * @throws NotEnoughMemoryException
     * @throws DoEditException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     * @throws ProbNodeNotFoundException
     */
    private void evaluate ()
        throws WrongGraphStructureException,
        NotEnoughMemoryException,
        ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NonProjectablePotentialException,
        WrongCriterionException,
        ProbNodeNotFoundException
    {
        if (!isEvaluated ())
        {
            if (reducedProbNet == null)
            {
                reducedProbNet = BasicOperations.removeSuperValueNodes (probNet, false);
            }
            markovDecisionNetwork = new MarkovDecisionNetwork (reducedProbNet);
            // addUtilities();
            EliminationHeuristic heuristic = factoryHeuristic (markovDecisionNetwork);
            eliminationOrder = new ArrayList<Variable> ();
            // register the created heuristic as listener
            pNESupport.addUndoableEditListener (heuristic);
            Variable variableToDelete = heuristic.getVariableToDelete ();
            int numVariablesToEliminate = probNet.getChanceAndDecisionVariables ().size ();
            int numVariablesEliminated = 0;
            while (variableToDelete != null)
            {
                NodeType nodeType = reducedProbNet.getProbNode (variableToDelete).getNodeType ();
                boolean isLastVariable = (numVariablesEliminated + 1 == numVariablesToEliminate);
                if (nodeType == NodeType.CHANCE)
                {
                    eliminateChanceVariable (variableToDelete, isLastVariable);
                }
                else
                {
                    eliminateDecisionVariable (variableToDelete, isLastVariable);
                }
                numVariablesEliminated = numVariablesEliminated + 1;
                eliminationOrder.add (variableToDelete);
                variableToDelete = heuristic.getVariableToDelete ();
            }
            varEliminationIDState = VarEliminationIDStates.EVALUATED;
            // globalExpectedUtility = calculateSumUtilities();
            calculateOptimalStrategyFromUtilitiesTable ();
            policyNetwork = BasicOperations.constructPolicyNetwork (probNet, getOptimalStrategy (),
                                                                    false);
            varEliminationIDState = VarEliminationIDStates.EVALUATED;
            // removes the heuristic from pNESupport
            pNESupport.removeUndoableEditListener (heuristic);
        }
    }

    Strategy getOptimalStrategy ()
        throws NotEnoughMemoryException,
        WrongGraphStructureException,
        ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NonProjectablePotentialException,
        WrongCriterionException,
        ProbNodeNotFoundException
    {
        if (!isEvaluated ())
        {
            evaluate ();
        }
        return optimalStrategy;
    }

    private boolean isEvaluated ()
    {
        return (varEliminationIDState == VarEliminationIDStates.EVALUATED);
    }

    private void calculateOptimalStrategyFromUtilitiesTable ()
        throws NotEnoughMemoryException,
        WrongGraphStructureException,
        ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NonProjectablePotentialException,
        WrongCriterionException,
        ProbNodeNotFoundException
    {
        optimalStrategy = new Strategy (this.getUtilityTables ());
    }

    /**
     * Retrieves all the utilities, adds them, removes them from network and
     * puts the addition in network
     * @throws NotEnoughMemoryException
     */
    /*
     * private void addUtilities() throws NotEnoughMemoryException {
     * ArrayList<Potential> utilityPotentials =
     * markovDecisionNetwork.getPotentialsType(NodeType.UTILITY); if
     * (utilityPotentials.size() > 1) { Potential newUtility =
     * DiscretePotentialOperations.sum(utilityPotentials); for(Potential
     * oldUtilityPotential : utilityPotentials) {
     * markovDecisionNetwork.removePotential(oldUtilityPotential); }
     * markovDecisionNetwork.addPotential(newUtility); } }
     */
    /**
     * Retrieves the sum of the utilities of a set of utility nodes in a network
     * without chance and decision variables
     * @throws NotEnoughMemoryException
     */
    private double calculateSumUtilities ()
    {
        Potential newUtility = null;
        ArrayList<Potential> utilityPotentials = markovDecisionNetwork.getPotentialsRole (PotentialRole.UTILITY);
        if (utilityPotentials.size () > 1)
        {
            try
            {
                newUtility = DiscretePotentialOperations.sum (utilityPotentials);
            }
            catch (NotEnoughMemoryException e)
            {
                e.printStackTrace ();
            }
        }
        else
        {
            newUtility = utilityPotentials.get (0);
        }
        return ((TablePotential) newUtility).values[0];
    }

    /**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void eliminateChanceVariable (Variable variableToDelete, boolean isLastVariable)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveChanceNodeIDEdit edit = new CRemoveChanceNodeIDEdit (markovDecisionNetwork,
                                                                    variableToDelete, this,
                                                                    isLastVariable);
        pNESupport.announceEdit (edit);
        pNESupport.doEdit (edit);
    }

    /**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void eliminateDecisionVariable (Variable variableToDelete, boolean isLastVariable)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveDecisionNodeIDEdit edit = new CRemoveDecisionNodeIDEdit (markovDecisionNetwork,
                                                                        variableToDelete, this,
                                                                        isLastVariable);
        pNESupport.announceEdit (edit);
        pNESupport.doEdit (edit);
    }

    /**
     * Creates an heuristic associated to <code>network</code>
     * @param network <code>MarkovDecisionNetwork</code>
     * @return <code>EliminationHeuristic</code>
     */
    private EliminationHeuristic factoryHeuristic (MarkovDecisionNetwork network)
    {
        EliminationHeuristic heuristic = new SimpleEliminationID (network);
        ((SimpleEliminationID) heuristic).setPartialOrder (network.getPartialOrder ());
        return heuristic;
    }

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
        WrongCriterionException,
        WrongGraphStructureException,
        ProbNodeNotFoundException,
        IncompatibleEvidenceException
    {
        if (!isEvaluated ())
        {
            evaluate ();
        }
        VarEliminationBN auxVarElimination = constructAuxiliarInference ();
        return auxVarElimination.getIndividualProbabilities (variablesOfInterest);
    }

    @Override
    public StrategyUtilities getUtilityTables ()
        throws NotEnoughMemoryException,
        WrongGraphStructureException,
        ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NonProjectablePotentialException,
        WrongCriterionException,
        ProbNodeNotFoundException
    {
        if (!isEvaluated ())
        {
            evaluate ();
        }
        return utilityTables;
    }

    @Override
    public Double getGlobalExpectedUtility ()
        throws NotEnoughMemoryException,
        WrongGraphStructureException,
        ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NonProjectablePotentialException,
        WrongCriterionException,
        ProbNodeNotFoundException
    {
        if (!isEvaluated ())
        {
            evaluate ();
        }
        return globalExpectedUtility;
    }

    /*
     * (non-Javadoc)
     * @see org.openmarkov.core.inference.Inference#getExpectedUtilities()
     */
    @Override
    public Hashtable<Variable, Double> getExpectedUtilities ()
        throws NotEnoughMemoryException,
        WrongGraphStructureException,
        ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NonProjectablePotentialException,
        WrongCriterionException,
        NotEvaluableNetworkException,
        ProbNodeNotFoundException,
        IncompatibleEvidenceException,
        NormalizeNullVectorException
    {
        if (!isEvaluated ())
        {
            evaluate ();
        }
        // }
        VarEliminationBN auxVarElimination = constructAuxiliarInference ();
        // For every utility node we calculate the expected utility
        for (Variable utilityNode : utilityFunctions.keySet ())
        {
            ArrayList<Node> parentsUtilityNode = this.probNet.getProbNode (utilityNode.getName ()).getNode ().getParents ();
            ArrayList<ProbNode> probNodesParentsUtilityNode = ProbNet.getProbNodesOfNodes (parentsUtilityNode);
            ArrayList<Variable> variablesParentsUtilityNode = new ArrayList<Variable> ();
            for (ProbNode auxNode : probNodesParentsUtilityNode)
            {
                variablesParentsUtilityNode.add (auxNode.getVariable ());
            }
            ArrayList<Potential> potentials = new ArrayList<Potential> ();
            // Calculate the joint probability of the parents of the utility
            // node
            Potential joint = auxVarElimination.getJointProbability (variablesParentsUtilityNode);
            // Multiply the joint probability and the utility function to
            // calculate the expected utility by eliminating all the variables
            // from the product
            potentials.add (joint);
            potentials.add (utilityFunctions.get (utilityNode));
            double expectedUtility = ((TablePotential) (DiscretePotentialOperations.multiplyAndMarginalize (potentials,
                                                                                                            variablesParentsUtilityNode))).values[0];
            expectedUtilities.put (utilityNode, expectedUtility);
        }
        return expectedUtilities;
    }

    public VarEliminationBN constructAuxiliarInference ()
        throws NotEvaluableNetworkException
    {
        VarEliminationBN auxVarElimination = new VarEliminationBN (policyNetwork);
        auxVarElimination.setEvidence (evidence);
        return auxVarElimination;
    }

    /**
     * @param queryVariables <code>ArrayList</code> of <code>Variable</code>s.
     * @return One potential with the <code>variablesOfInterest</code>
     *         probability table.
     * @throws NotEvaluableNetworkException
     * @throws WrongCriterionException
     * @throws WrongGraphStructureException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NonProjectablePotentialException
     * @throws ProbNodeNotFoundException
     */
    /*
     * private Potential getJointProbability(ArrayList<Variable> queryVariables,
     * InferenceOptions inferenceOptions) throws NotEvaluableNetworkException,
     * NotEnoughMemoryException, WrongGraphStructureException,
     * ConstraintViolationException, CanNotDoEditException, DoEditException,
     * NonProjectablePotentialException, WrongCriterionException,
     * ProbNodeNotFoundException{ //if (!compiled){ evaluate(); //}
     * VarEliminationBN auxVarElimination = constructAuxiliarInference(); return
     * auxVarElimination.getJointProbability(queryVariables,inferenceOptions); }
     */
    @Override
    protected ArrayList<NetworkType> initializeNetworkTypesApplicable ()
    {
        ArrayList<NetworkType> networkTypes;
        networkTypes = new ArrayList<NetworkType> ();
        // networkTypes.add(BayesianNetworkType.getUniqueInstance());
        networkTypes.add (InfluenceDiagramType.getUniqueInstance ());
        return networkTypes;
    }

    @Override
    protected ArrayList<PNConstraint> initializeAdditionalConstraints ()
    {
        return new ArrayList<PNConstraint> ();
    }

    public void assignUtilityTable (Variable variable, TablePotential utilityTable)
    {
        utilityTables.assignUtilityTable (variable, utilityTable);
    }

	@Override
	public HashMap<Variable, Potential> getIndividualProbabilities()
			throws NotEnoughMemoryException, NormalizeNullVectorException,
			DoEditException, ConstraintViolationException,
			CanNotDoEditException, NotEvaluableNetworkException,
			NonProjectablePotentialException, WrongCriterionException,
			WrongGraphStructureException, ProbNodeNotFoundException,
			IncompatibleEvidenceException {
		// TODO Auto-generated method stub
		return null;
	}
}
