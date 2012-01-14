package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.type.NetworkType;

/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

/** Variable elimination algorithm for Bayesian networks and influence diagrams.
 * @author mluque
 * @version 1.0
 * @since OpenMarkov 1.0
 * @see openmarkov.graphs.Graph
 * @see openmarkov.networks.EvidenceCase
 * @see openmarkov.networks.Finding */
public abstract class VarEliminationAlgorithm extends InferenceAlgorithm{

	/** Set of network types where the algorithm can be applied. */
	private ArrayList<NetworkType> networkTypesApplicable;
	
	/** Set of additional constraints that the ProbNet must satisfy in conjunction with the constraints
	 * typical of the network types. Its initial value must be null, instead 
	 * of an empty ArrayList<PNCconstraint>, so that
	 * the method getRequiredConstraints of its child classes detect when this
	 * property has not been initialized */
	private ArrayList<PNConstraint> additionalConstraints;




	public VarEliminationAlgorithm(ProbNet probNet)
			throws NotEvaluableNetworkException {
		super(probNet);
		
	}
	
	protected abstract ArrayList<NetworkType> initializeNetworkTypesApplicable();


	protected abstract ArrayList<PNConstraint> initializeAdditionalConstraints();
	
	protected final ArrayList<NetworkType> getNetworkTypesApplicable() {
		
		if (networkTypesApplicable==null){
			networkTypesApplicable = initializeNetworkTypesApplicable();
		}
		
		return networkTypesApplicable;
	}
	
	/** This method must be overriden in the child classes */
	protected final Collection<PNConstraint> getAdditionalConstraints(){
			
			if (additionalConstraints==null){
				additionalConstraints = initializeAdditionalConstraints();
			}
			
			return additionalConstraints;
		}

	
	

	@Override
	public boolean isEvaluable(ProbNet probNet) {
		boolean isApplicable;
		
		ArrayList<NetworkType> networkTypes = initializeNetworkTypesApplicable();
		
		isApplicable = false;
		//Check that there is a network type applicable equal to type of probNet
		for (int i=0;(i<networkTypes.size())&&!isApplicable;i++){
			NetworkType auxType = networkTypes.get(i);
			isApplicable = (auxType == probNet.getNetworkType());
		}
		
		//Check that the probNet satisfies the specific constraints of the algorithm
		if (isApplicable){
			ArrayList<PNConstraint> additionalConstraints;
			additionalConstraints = initializeAdditionalConstraints();
			for (int i=0;(i<additionalConstraints.size())&&isApplicable;i++){
				isApplicable = additionalConstraints.get(i).checkProbNet(probNet);
			}
		}
		
		return isApplicable;
	}

}
