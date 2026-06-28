import { Admin, Resource, ListGuesser, EditGuesser } from 'react-admin';
import jsonServerProvider from 'ra-data-json-server';

import { Layout } from "./Layout";
const dataProvider = jsonServerProvider('https://api.restful-api.dev/collections');

export const App = () => <Admin layout={Layout}>


            {/* React-Admin sẽ tự động gọi API và vẽ ra bảng dữ liệu */}
        <Resource name="posts" list={ListGuesser} edit={EditGuesser} />
        <Resource name="users" list={ListGuesser} />
        <Resource name="comments" list={ListGuesser} />
</Admin>;
