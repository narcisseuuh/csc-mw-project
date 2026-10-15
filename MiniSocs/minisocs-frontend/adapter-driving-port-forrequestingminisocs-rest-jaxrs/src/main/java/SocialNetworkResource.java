package minisocs.rest;

import minisocs.api.exceptions.UnfeasibleOperation;
import minisocs.api.port.driving.forrequestingminisocs.commands.AddMemberToSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.CloseSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.CreateSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.ListMembersSocialNetworkCommand;
import minisocs.api.port.driving.forrequestingminisocs.commands.ListModeratorsSocialNetworkCommand;
import minisocs.api.beans.SocialNetworkListBean;
import minisocs.api.beans.UserListBean;
import minisocs.common.UtilSerialiser;

import com.fasterxml.jackson.core.JsonProcessingException;

// Defined in jsr311
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;

@Path("/socialnetwork/")
@Consumes({ MediaType.TEXT_PLAIN })
@Produces({ MediaType.TEXT_PLAIN })
public class SocialNetworkResource extends AbstractResource {
  
  public SocialNetworkResource() {
    super();
  }

  @POST
  @Path("create")
  public Response createSocialNetwork(final String socialNetworkString) {
    try {
      CreateSocialNetworkCommand socialNetwork =
        UtilSerialiser.readValue(socialNetworkString, CreateSocialNetworkCommand.class);
      accessApplicationFacade().createSocialNetwork(socialNetwork);
    } catch (IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
    return Response.status(Status.OK).build();
  }

  @GET
  @Path("list")
  public Response listSocialNetworks() {
    SocialNetworkListBean socialNetworkListBean = new SocialNetworkListBean(
      accessApplicationFacade().listSocialNetworks()
    );
    try {
      return Response.status(Status.OK).entity(
        UtilSerialiser.writeValueAsString(socialNetworkListBean)
      ).build();
    } catch (JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
  }

  @DELETE
  @Path("{socialnetwork}/close")
  public Response closeSocialNetwork(
    @PathParam("socialnetwork") String socialNetwork,
    @QueryParam("pseudo") String pseudo
  ) {
    try {
      CloseSocialNetworkCommand closingCommand =
        new CloseSocialNetworkCommand(pseudo, socialNetwork);
      accessApplicationFacade().closeSocialNetwork(closingCommand);
    } catch(IllegalArgumentException | UnfeasibleOperation e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
    return Response.status(Status.OK).build();
  }

  @GET
  @Path("{socialnetwork}/members")
  public Response listSocialNetworkMembers(
    @PathParam("socialnetwork") String socialNetwork
  ) {
    try {
      ListMembersSocialNetworkCommand listMembersCommand =
        new ListMembersSocialNetworkCommand(socialNetwork);
      UserListBean userListBean =
        new UserListBean(
          accessApplicationFacade()
            .listMembersSocialNetwork(listMembersCommand)
        );
      return Response.status(Status.OK).entity(
        UtilSerialiser.writeValueAsString(userListBean)
      ).build();
    } catch(IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
  }

  @GET
  @Path("{socialnetwork}/moderators")
  public Response listSocialNetworkModerators(
    @PathParam("socialnetwork") String socialNetwork
  ) {
    try {
      ListModeratorsSocialNetworkCommand listModeratorsCommand =
        new ListModeratorsSocialNetworkCommand(socialNetwork);
      UserListBean userListBean =
        new UserListBean(
          accessApplicationFacade()
            .listModeratorsSocialNetwork(listModeratorsCommand)
        );
      return Response.status(Status.OK).entity(
        UtilSerialiser.writeValueAsString(userListBean)
      ).build();
    } catch(IllegalArgumentException | UnfeasibleOperation | JsonProcessingException e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
  }

  @PUT
  @Path("{socialnetwork}/add_member")
  public Response addMember(
    @PathParam("socialnetwork") String socialNetwork,
    @QueryParam("moderator") String moderator,
    final String pseudo
  ) {
    try {
      AddMemberToSocialNetworkCommand addMemberCommand =
        new AddMemberToSocialNetworkCommand(moderator, socialNetwork, pseudo);
      accessApplicationFacade().addMemberToSocialNetwork(addMemberCommand);
      return Response.status(Status.OK).build();
    } catch(IllegalArgumentException | UnfeasibleOperation e) {
      return Response.status(Status.BAD_REQUEST).entity(e.getLocalizedMessage()).build();
    }
  }
}