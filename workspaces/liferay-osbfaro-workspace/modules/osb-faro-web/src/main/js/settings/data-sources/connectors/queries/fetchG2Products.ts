import sendRequest from 'shared/util/request';
import {G2Product} from '../utils/types';

export const fetchG2Products = ({
	apiToken,
	dataSourceId,
	groupId,
}: {
	apiToken?: string;
	dataSourceId?: string;
	groupId: string;
}): Promise<G2Product[]> =>
	sendRequest({
		data: {apiToken, dataSourceId},
		method: 'POST',
		path: `contacts/${groupId}/connector/g2/products`,
	});
