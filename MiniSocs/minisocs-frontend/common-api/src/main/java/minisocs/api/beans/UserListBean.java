package minisocs.api.beans;

import java.util.List;

import minisocs.api.port.driving.forrequestingminisocs.returnvalues.UserReturnValue;

public record UserListBean(List<UserReturnValue> users) {

}
