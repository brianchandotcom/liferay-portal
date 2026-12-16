import {fetchG2Products} from '../queries/fetchG2Products';
import {useRequest} from 'shared/hooks/useRequest';

export const useG2Products = ({
	apiToken,
	dataSourceId,
	groupId,
}: {
	apiToken: string;
	dataSourceId?: string;
	groupId: string;
}) => {
	const {data, error, loading} = useRequest({
		dataSourceFn: fetchG2Products,
		debounceDelay: 500,
		initialState: {data: null, error: false, loading: false},
		resetStateIfSkipingRequest: true,
		skipRequest: !apiToken && !dataSourceId,
		variables: {apiToken: apiToken || undefined, dataSourceId, groupId},
	});

	return {
		g2Products: data,
		hasG2ProductsError: error,
		isLoadingG2Products: loading,
	};
};
