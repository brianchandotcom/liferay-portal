/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

export default function FolderSummary({
	entriesCount,
	subfoldersCount,
}: {
	entriesCount: number;
	subfoldersCount: number;
}) {
	return (
		<section className="bg-white border c-p-3 rounded-lg">
			<h2 className="font-weight-semi-bold mb-1 text-1 text-secondary text-uppercase">
				{Liferay.Language.get('inside-this-folder')}
			</h2>

			<dl className="mb-0 text-2 text-dark">
				<div className="d-flex justify-content-between py-1">
					<dt className="font-weight-normal">
						{Liferay.Language.get('subfolders')}
					</dt>

					<dd className="font-weight-semi-bold mb-0">
						{subfoldersCount}
					</dd>
				</div>

				<div className="d-flex justify-content-between py-1">
					<dt className="font-weight-normal">
						{Liferay.Language.get('entries')}
					</dt>

					<dd className="font-weight-semi-bold mb-0">
						{entriesCount}
					</dd>
				</div>
			</dl>
		</section>
	);
}
