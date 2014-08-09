package org.openmarkov.inference.variableEliminationDAN;

import static org.junit.Assert.assertNotNull;

import org.junit.Test;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.factory.DANFactory;
import org.openmarkov.core.inference.PartialOrderDAN;

public class SkeletonTest {

	@Test
	public void testSkeletonDecideTestDAN() throws NodeNotFoundException, NodeNotFoundException {
		
		
		ProbNet dan = DANFactory.buildDatingDAN();
	
		PartialOrderDAN order = new PartialOrderDAN(dan);
		
		
		assertNotNull(order);
		
		Skeleton skeleton = new Skeleton(dan,order);
		
		assertNotNull(skeleton);
		
	}
}
