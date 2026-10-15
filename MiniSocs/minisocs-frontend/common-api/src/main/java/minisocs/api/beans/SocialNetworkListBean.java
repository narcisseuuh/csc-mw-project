package minisocs.api.beans;

import java.util.List;

import minisocs.api.port.driving.forrequestingminisocs.returnvalues.SocialNetworkReturnValue;

public record SocialNetworkListBean(List<SocialNetworkReturnValue> socialNetworks) {

}
