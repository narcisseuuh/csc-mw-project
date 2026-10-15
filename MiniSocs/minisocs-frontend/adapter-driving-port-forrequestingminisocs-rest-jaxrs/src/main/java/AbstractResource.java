package minisocs.rest;

import minisocs.MiniSocsAPI;

/**
 * This class defines the common behaviour of all the REST resources.
 */
public class AbstractResource {
  private static MiniSocsAPI applicationFacade;
  protected AbstractResource() {
    super();
  }
  public static void setApplicationFacade(final MiniSocsAPI facade) {
    applicationFacade = facade;
  }
  protected static MiniSocsAPI accessApplicationFacade() {
    if (applicationFacade == null) {
      throw new IllegalStateException("the reference to the facade has not been set");
    }
    return applicationFacade;
  }
}