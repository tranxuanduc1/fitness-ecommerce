import { Authenticated, Refine } from "@refinedev/core";
import { RefineKbar, RefineKbarProvider } from "@refinedev/kbar";
import {
  ErrorComponent,
  ThemedLayout,
  ThemedSider,
  useNotificationProvider,
} from "@refinedev/antd";
import "@refinedev/antd/dist/reset.css";
import routerProvider, {
  CatchAllNavigate,
  DocumentTitleHandler,
  NavigateToResource,
  UnsavedChangesNotifier,
} from "@refinedev/react-router";
import { App as AntdApp } from "antd";
import { BrowserRouter, Outlet, Route, Routes } from "react-router";
import { ResourceFormPage, ResourceListPage, ResourceShowPage } from "./components/admin-resource-pages";
import { menuCategoryConfigs, resourceConfigs } from "./components/admin-resources";
import { Header } from "./components/header";
import { ColorModeContextProvider } from "./contexts/color-mode";
import { Login } from "./pages/login";
import { authProvider } from "./providers/auth";
import { dataProvider } from "./providers/data";

function App() {
  const defaultResource = resourceConfigs[0];

  return (
    <BrowserRouter>
      <RefineKbarProvider>
        <ColorModeContextProvider>
          <AntdApp>
            <Refine
              dataProvider={dataProvider}
              notificationProvider={useNotificationProvider}
              routerProvider={routerProvider}
              authProvider={authProvider}
              resources={[
                ...menuCategoryConfigs.map((category) => ({
                  name: category.name,
                  meta: {
                    label: category.label,
                    icon: category.icon,
                  },
                })),
                ...resourceConfigs.map((resource) => ({
                  name: resource.name,
                  list: `/${resource.path}`,
                  create: resource.creatable ? `/${resource.path}/create` : undefined,
                  edit: resource.editable ? `/${resource.path}/edit/:id` : undefined,
                  show: `/${resource.path}/show/:id`,
                  meta: {
                    canDelete: resource.deletable ?? true,
                    icon: resource.icon,
                    parent: resource.parent,
                  },
                })),
              ]}
              options={{
                syncWithLocation: true,
                warnWhenUnsavedChanges: true,
                projectId: "hTOhhA-YRi5eF-uVToMW",
              }}
            >
              <Routes>
                <Route
                  element={
                    <Authenticated
                      key="authenticated-inner"
                      fallback={<CatchAllNavigate to="/login" />}
                    >
                      <ThemedLayout
                        Header={Header}
                        Sider={(props) => <ThemedSider {...props} fixed />}
                      >
                        <Outlet />
                      </ThemedLayout>
                    </Authenticated>
                  }
                >
                  <Route
                    index
                    element={
                      <NavigateToResource resource={defaultResource.name} />
                    }
                  />
                  {resourceConfigs.map((resource) => (
                    <Route key={resource.name} path={`/${resource.path}`}>
                      <Route
                        index
                        element={<ResourceListPage config={resource} />}
                      />
                      {resource.creatable ? (
                        <Route
                          path="create"
                          element={
                            <ResourceFormPage config={resource} mode="create" />
                          }
                        />
                      ) : null}
                      {resource.editable ? (
                        <Route
                          path="edit/:id"
                          element={
                            <ResourceFormPage config={resource} mode="edit" />
                          }
                        />
                      ) : null}
                      <Route
                        path="show/:id"
                        element={<ResourceShowPage config={resource} />}
                      />
                    </Route>
                  ))}
                  <Route path="*" element={<ErrorComponent />} />
                </Route>
                <Route
                  element={
                    <Authenticated
                      key="authenticated-outer"
                      fallback={<Outlet />}
                    >
                      <NavigateToResource />
                    </Authenticated>
                  }
                >
                  <Route path="/login" element={<Login />} />
                </Route>
              </Routes>

              <RefineKbar />
              <UnsavedChangesNotifier />
              <DocumentTitleHandler />
            </Refine>
          </AntdApp>
        </ColorModeContextProvider>
      </RefineKbarProvider>
    </BrowserRouter>
  );
}

export default App;
