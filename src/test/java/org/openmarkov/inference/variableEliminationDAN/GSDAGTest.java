/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/
package org.openmarkov.inference.variableEliminationDAN;

import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;

import org.junit.Test;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;

/**
 * @author manolo
 *
 */
public class GSDAGTest {

	
	@Test
	public void testSkeletonDecideTestDAN() throws NodeNotFoundException, ProbNodeNotFoundException {
		
		//ProbNet dan = NetsFactory.buildDecideTestDAN();
		//ProbNet dan = NetsFactory.buildDiabetesDAN();
		//ProbNet dan = NetsFactory.buildThreePhasesOfTestsDAN();
		//ProbNet dan = NetsFactory.buildTwoPhasesOfTestsDAN(2);
		ProbNet dan = NetsFactory.buildNTestsDAN(4);
		//ProbNet dan = NetsFactory.buildDatingDAN();
	
		//PartialOrderDAN order = new PartialOrderDAN(dan);
		
		//saveToFile(order.toStringForGraphviz(),"/home/manolo/partialorder.dot");
		
		//Skeleton skeleton = new Skeleton(dan,order);
		
		GSDAG gsdag = new GSDAG(dan);
		
		SkeletonTest.saveToFile(gsdag.toStringForGraphviz(),"/home/manolo/gsdag.dot");
		
	}
	
	
}
