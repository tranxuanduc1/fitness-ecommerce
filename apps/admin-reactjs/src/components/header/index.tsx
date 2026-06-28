import type { RefineThemedLayoutHeaderProps } from "@refinedev/antd";
import { useLogout } from "@refinedev/core";
import {
  Layout as AntdLayout,
  Button,
  Space,
  Switch,
  theme,
  Typography,
} from "antd";
import React, { useContext } from "react";
import { ColorModeContext } from "../../contexts/color-mode";

const { Text } = Typography;
const { useToken } = theme;

export const Header: React.FC<RefineThemedLayoutHeaderProps> = ({
  sticky = true,
}) => {
  const { token } = useToken();
  const { mutate: logout } = useLogout();
  const { mode, setMode } = useContext(ColorModeContext);

  const headerStyles: React.CSSProperties = {
    backgroundColor: token.colorBgElevated,
    display: "flex",
    justifyContent: "flex-end",
    alignItems: "center",
    padding: "0px 24px",
    height: "64px",
  };

  if (sticky) {
    headerStyles.position = "sticky";
    headerStyles.top = 0;
    headerStyles.zIndex = 1;
  }

  return (
    <AntdLayout.Header style={headerStyles}>
      <Space>
        <Switch
          checkedChildren="Dark"
          unCheckedChildren="Light"
          onChange={() => setMode(mode === "light" ? "dark" : "light")}
          defaultChecked={mode === "dark"}
        />
        <Space direction="vertical" size={0} style={{ marginLeft: "8px" }}>
          <Text strong>Commerce Admin</Text>
          {/* <Text type="secondary">Internal operations panel</Text> */}
        </Space>
        <Button onClick={() => logout()} type="text">
          Logout
        </Button>
      </Space>
    </AntdLayout.Header>
  );
};
